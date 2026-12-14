package com.predator.common.gameplay.entity.projectile;

import com.blib.api.common.block.v1.BlockBreakProgressManager;
import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.predator.common.gameplay.entity.living.yautja.YautjaTier;
import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorItems;
import com.predator.common.registry.tag.PredatorEntityTypeTags;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The returning disc. Outbound, it steers to the nearest target not yet struck within {@link #SEEK_RANGE}; after
 * {@link #MAX_BOUNCES} hits, a block strike or the outbound time running out, it flies home and hands the thrown stack
 * back on contact.
 */
public class SmartDiscProjectile extends ThrowableItemProjectile implements LeafPiercing {

    /** How many distinct entities one throw may strike before it must come home. */
    private static final int MAX_BOUNCES = 3;

    /** How far the disc looks for its next victim, in blocks. */
    private static final double SEEK_RANGE = 8.0;

    /** Blocks per tick while hunting. */
    private static final double SEEK_SPEED = 0.9;

    /** Blocks per tick on the way home. Faster, so a returning disc does not linger in the fight. */
    private static final double RETURN_SPEED = 1.1;

    /** Ticks before it gives up hunting and returns regardless. */
    private static final int OUTBOUND_TICKS = 120;

    /**
     * Ticks after which a disc that cannot reach its owner drops (a yautja's just vanishes) rather than orbiting
     * forever.
     */
    private static final int MAX_LIFETIME_TICKS = 400;

    private static final float DAMAGE = 5.0F;

    /** Deep red on the way out. */
    private static final Vector3f TRAIL_RED = new Vector3f(0.78F, 0.09F, 0.09F);

    /** Brighter coming back, so the leg that is heading AT you reads differently. */
    private static final Vector3f TRAIL_RED_RETURNING = new Vector3f(1.0F, 0.26F, 0.20F);

    /** Smaller than the 0.25-block disc it marks. */
    private static final float TRAIL_PARTICLE_SIZE = 0.35F;

    private static final int TRAIL_INTERVAL_TICKS = 2;

    private static final float BLOCK_DAMAGE = 2.0F;

    /** Who has already been struck this throw; without it the seek would keep finding the mob it just hit. */
    private final List<UUID> struck = new ArrayList<>();

    /** Pitch wander on the impact sounds. */
    private static final float HIT_PITCH_SPREAD = 0.14F;

    private boolean returning;

    /**
     * Set once a homeward disc has flown through a block: from then on it hits nobody, so it never hits through a wall.
     */
    private boolean passedThroughWall;

    /** Client-side only: the flight hum is started once, on the first tick this disc is seen. */
    private boolean loopStarted;

    public SmartDiscProjectile(EntityType<? extends ThrowableItemProjectile> entityType, Level level) {
        super(entityType, level);
    }

    public SmartDiscProjectile(Level level, LivingEntity livingEntity) {
        super(PredatorEntityTypes.SMART_DISC.get(), livingEntity, level);
        // A yautja throws a copy and keeps its own disc in hand, so its throw must never turn into an item: not on the
        // catch (that would overwrite whatever it holds by then) and not on the ground if it dies mid-throw. A creative
        // throw keeps the disc in hand too, so it is free as well, or every throw would add another disc.
        this.free = livingEntity instanceof com.predator.common.gameplay.entity.living.yautja.Yautja
            || livingEntity instanceof Player player && player.getAbilities().instabuild;
    }

    /**
     * Set for a yautja's or a creative player's throw; see the constructor. Saved, so a reloaded disc still yields
     * nothing.
     */
    private boolean free;

    @Override
    public void addAdditionalSaveData(@NotNull net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Free", free);
    }

    @Override
    public void readAdditionalSaveData(@NotNull net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.free = tag.getBoolean("Free");
    }

    @Override
    protected @NotNull Item getDefaultItem() {
        return PredatorItems.SMART_DISC.get();
    }

    /** A disc in flight must not arc; the steering below is the only thing that changes its course. */
    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide) {
            // Started on the client, once, so it can follow the disc (see SmartDiscSoundInstance).
            if (!loopStarted) {
                loopStarted = true;
                com.predator.client.sound.SmartDiscClientSounds.startLoop(this);
            }

            return;
        }

        if (isRemoved()) {
            return;
        }

        if (getOwner() == null || tickCount > MAX_LIFETIME_TICKS) {
            dropDisc();
            discard();

            return;
        }

        if (!returning && tickCount > OUTBOUND_TICKS) {
            turnForHome();
        }

        if (returning) {
            steerHome();
        } else {
            steerToNextTarget();
        }

        spawnTrail();
    }

    /**
     * A small red trail, one particle every other tick so its doubled-back path doesn't become a solid rope. Brighter
     * on the way home, when the disc is coming at the player.
     */
    private void spawnTrail() {
        if (!(level() instanceof ServerLevel serverLevel) || tickCount % TRAIL_INTERVAL_TICKS != 0) {
            return;
        }

        serverLevel.sendParticles(
            new DustParticleOptions(returning ? TRAIL_RED_RETURNING : TRAIL_RED, TRAIL_PARTICLE_SIZE),
            getX(),
            getY(),
            getZ(),
            1,
            0.03,
            0.03,
            0.03,
            0.0
        );
    }

    /** Hunts the nearest thing it has not already hit. Keeps its current heading when there is nothing to seek. */
    private void steerToNextTarget() {
        var target = findNextTarget();

        if (target == null) {
            return;
        }

        var toTarget = target.getEyePosition().subtract(position()).normalize();

        setDeltaMovement(toTarget.scale(SEEK_SPEED));
    }

    /** The impacts wander in pitch like the whip's, so repeated hits are not identical clicks. */
    private float variedPitch() {
        return com.predator.common.gameplay.whip.WhipCord.variedPitch(random, HIT_PITCH_SPREAD);
    }

    /** The one place the disc turns for home. The return sound plays on the catch (returnToOwner), not here. */
    private void turnForHome() {
        if (returning) {
            return;
        }

        returning = true;
    }

    private void steerHome() {
        var owner = getOwner();

        if (owner == null) {
            return;
        }

        var toOwner = owner.getEyePosition().subtract(position());

        setDeltaMovement(toOwner.normalize().scale(RETURN_SPEED));

        if (getBoundingBox().inflate(0.5).intersects(owner.getBoundingBox())) {
            returnToOwner(owner);
        }
    }

    /**
     * {@return the nearest valid target not yet struck this throw, or null}
     */
    private @Nullable LivingEntity findNextTarget() {
        var candidates = level().getEntitiesOfClass(
            LivingEntity.class,
            getBoundingBox().inflate(SEEK_RANGE),
            candidate -> candidate != getOwner()
                && candidate.isAlive()
                && !struck.contains(candidate.getUUID())
                && !candidate.getType().is(PredatorEntityTypeTags.PREDATORS)
                && !BLibEntityPredicates.isInvulnerable(candidate)
        );

        LivingEntity nearest = null;
        var nearestDistance = Double.MAX_VALUE;

        for (var candidate : candidates) {
            var distance = candidate.distanceToSqr(this);

            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = candidate;
            }
        }

        return nearest;
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        if (level().isClientSide || !(result.getEntity() instanceof LivingEntity target) || getOwner() == null) {
            return;
        }

        // Passing through its owner on the way home is the disc being caught, not a hit.
        if (target == getOwner()) {
            returnToOwner(target);

            return;
        }

        if (struck.contains(target.getUUID()) || passedThroughWall) {
            return;
        }

        // Scaled by the thrower's tier (YautjaTier.scaleThrown); a player's throw is unchanged. thrown(this, owner)
        // credits the owner and lets limb hitboxes read the projectile's path.
        target.hurt(damageSources().thrown(this, getOwner()), YautjaTier.scaleThrown(getOwner(), DAMAGE));

        // After the owner check, so only a real hit plays this sound, never a catch.
        level()
            .playSound(
                null,
                target.blockPosition(),
                PredatorSoundEvents.SMART_DISC_HIT_ENTITY.get(),
                net.minecraft.sounds.SoundSource.PLAYERS,
                1.0F,
                variedPitch()
            );
        struck.add(target.getUUID());

        // super.onHitEntity is not called: it would discard the disc on its first hit.
        if (struck.size() >= MAX_BOUNCES) {
            turnForHome();
        }
    }

    /** Claim mods answer through the break event, asked as a question so break listeners change nothing. */
    private boolean mayChipBlock(net.minecraft.core.BlockPos pos) {
        if (getOwner() instanceof net.minecraft.world.entity.player.Player player) {
            var state = level().getBlockState(pos);

            return player.mayBuild()
                && level().mayInteract(player, pos)
                && com.blib.api.common.block.v1.BlockBreakQuery.ask(
                    () -> com.predator.Predator.MOD.events().preBlockBreak().dispatcher().invoke(level(), player, pos, state)
                );
        }

        return level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
    }

    /**
     * A wall ends the outbound run, so a disc that clips terrain comes back rather than grinding along it. A disc
     * already on its way home flies through terrain without striking it again, and strikes no mob after that.
     */
    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        if (level().isClientSide) {
            return;
        }

        if (returning) {
            passedThroughWall = true;
            return;
        }

        // Vanilla moves the disc by its velocity right after this hit, which would sink it into the wall and make it
        // strike the same block again next tick. It waits on the face instead; the turn home below sets its new
        // heading.
        var face = result.getDirection();
        setPos(result.getLocation().add(face.getStepX() * 0.05D, face.getStepY() * 0.05D, face.getStepZ() * 0.05D));
        setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);

        // A player's throw chips blocks only where that player could break them (not adventure mode, spawn protection
        // or a land claim); anyone else's only with mobGriefing on, as with every other yautja block effect.
        if (mayChipBlock(result.getBlockPos())) {
            BlockBreakProgressManager.damage(level(), result.getBlockPos(), BLOCK_DAMAGE);
        }

        // Wood for logs, metal for metal blocks, stone for stone and ore, general for anything else.
        level()
            .playSound(
                null,
                result.getBlockPos(),
                ImpactMaterial.forBlock(level().getBlockState(result.getBlockPos())),
                net.minecraft.sounds.SoundSource.PLAYERS,
                1.0F,
                variedPitch()
            );
        turnForHome();
    }

    /**
     * Hands back the actual thrown stack (see discStack), so a named or enchanted disc keeps its name and enchantments.
     */
    private void returnToOwner(Entity owner) {
        if (isRemoved()) {
            return;
        }

        // The return sound plays at the owner, on the catch.
        level()
            .playSound(
                null,
                owner.blockPosition(),
                PredatorSoundEvents.SMART_DISC_RETURN.get(),
                net.minecraft.sounds.SoundSource.PLAYERS,
                1.0F,
                1.0F
            );

        // A yautja's or creative player's throw was a copy; their own disc never left their hand or rack.
        if (free) {
            discard();
            return;
        }

        var stack = discStack();

        if (owner instanceof Player player && !BLibEntityPredicates.isInvulnerable(player)) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        } else if (
            owner instanceof com.predator.common.gameplay.entity.living.yautja.Yautja yautja
                && yautja.isWeaponLocked()
                && !yautja.getMainHandItem().isEmpty()
        ) {
            // Only a yautja's disc saved before its throws were marked free gets here. A locked hand is not
            // overwritten:
            // the disc goes into the rack, or is dropped if that is full.
            if (!(yautja.getInventory().addItemStack(stack) instanceof com.blib.api.common.inventory.v1.BLibInventory.AddResult.Success)) {
                yautja.spawnAtLocation(stack);
            }
        } else if (owner instanceof Player player) {
            // An owner who threw in survival and is now creative or spectator: the disc was paid for, so it comes back
            // into the inventory like anyone else's, never over what they hold.
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        } else if (owner instanceof LivingEntity living) {
            // A yautja catches it back into an empty hand rather than dropping it at its feet. A held item is never
            // replaced (it was deleted); the disc drops beside it instead.
            if (living.getMainHandItem().isEmpty()) {
                living.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
            } else {
                living.spawnAtLocation(stack);
            }
        }

        discard();
    }

    private void dropDisc() {
        if (level().isClientSide || free) {
            return;
        }

        var drop = new ItemEntity(level(), getX(), getY(), getZ(), discStack());

        drop.setDefaultPickUpDelay();
        level().addFreshEntity(drop);
    }

    private ItemStack discStack() {
        var stack = getItem().copy();

        if (stack.isEmpty()) {
            stack = new ItemStack(PredatorItems.SMART_DISC.get());
        }

        stack.setCount(1);

        return stack;
    }
}
