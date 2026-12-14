package com.predator.common.gameplay.entity.projectile;

import com.blib.api.common.block.v1.BlockBreakProgressManager;
import com.predator.common.gameplay.entity.living.yautja.YautjaTier;
import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * A thrown blade that can be recovered. An intact blade lodges in the block it hits and is collected by walking into
 * it; a mob hit drops it; a break leaves a veritanium shard. Nothing in the parent classes discards a throwable on
 * impact, so every hit path here must end the flight itself or it strikes again next tick.
 */
public class ShurikenProjectile extends ThrowableItemProjectile implements LeafPiercing {

    /** Ticks before an unrecovered shuriken in flight gives up (15 seconds). */
    private static final int MAX_LIFETIME_TICKS = 300;

    /** Damage on a direct hit. */
    private static final float DAMAGE = 5.0F;

    private static final float BLOCK_DAMAGE = 2.0F;

    /**
     * Chance the blade breaks instead of surviving: about six throws per blade on average. A break leaves its shard.
     */
    private static final float BREAK_CHANCE = 0.15F;

    /** How far the blade backs off the surface so its light sample stays in air. Not final so it can be hot-swapped. */
    private static double LODGE_BACKOFF = 0.02;

    /**
     * How far the blade appears to sink into the face, in blocks. Applied in the renderer: an entity origin inside a
     * solid block samples light 0 and renders black.
     */
    public static float LODGE_VISUAL_DEPTH = -0.04F;

    /** Set the moment a blade is put on the ground, so one throw can never leave two. */
    private boolean dropped;

    /**
     * A throw that cost nothing (creative, or a yautja's) yields nothing: the blade vanishes on touch and leaves no
     * item or shard. Saved with the entity so a lodged blade keeps the rule across a reload.
     */
    private boolean creative;

    /** Ticks spent lodged. Saved, so a free blade's one-minute stay does not restart on a reload. */
    private int lodgedTicks;

    /** Synced: the client renderer needs it to stop the spin once the blade sticks. */
    private static final EntityDataAccessor<Boolean> LODGED = SynchedEntityData.defineId(
        ShurikenProjectile.class,
        EntityDataSerializers.BOOLEAN
    );

    public ShurikenProjectile(EntityType<? extends ThrowableItemProjectile> entityType, Level level) {
        super(entityType, level);
    }

    public ShurikenProjectile(Level level, LivingEntity livingEntity) {
        super(PredatorEntityTypes.SHURIKEN.get(), livingEntity, level);
        // A yautja's throw is treated like a creative one: its ammo is infinite, so its blades must not become a farm.
        this.creative = livingEntity instanceof Player player && player.getAbilities().instabuild
            || livingEntity instanceof com.predator.common.gameplay.entity.living.yautja.Yautja;
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Creative", creative);
        // Lodged is saved so a stuck blade stays stuck after a reload; vanilla already saves NoGravity and Motion.
        tag.putBoolean("Lodged", isLodged());
        tag.putInt("LodgedTicks", lodgedTicks);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.creative = tag.getBoolean("Creative");
        entityData.set(LODGED, tag.getBoolean("Lodged"));
        this.lodgedTicks = tag.getInt("LodgedTicks");
    }

    @Override
    protected @NotNull Item getDefaultItem() {
        return PredatorItems.SHURIKEN.get();
    }

    /** How long a lodged creative or yautja blade stays (a minute, as a stuck arrow). */
    private static final int LODGED_CREATIVE_TICKS = 1200;

    @Override
    public void tick() {
        super.tick();

        // A lodged blade is never reaped by the lifetime timer; it waits to be collected. Except a creative or yautja
        // throw, which gives nothing when collected: like a skeleton's stuck arrow, it goes after a minute, or every
        // miss of a yautja's endless supply stayed in the world (and the save) for good.
        if (isLodged()) {
            lodgedTicks++;

            if (creative && !level().isClientSide && lodgedTicks > LODGED_CREATIVE_TICKS) {
                discard();
            }
            return;
        }

        if (tickCount > MAX_LIFETIME_TICKS) {
            // Dropped, not killed: one that flew off a cliff and timed out is still the player's shuriken.
            dropBlade();
            discard();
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

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        super.onHitBlock(result);

        if (level().isClientSide) {
            return;
        }

        // A player's throw chips blocks only where that player could break them (not adventure mode, spawn protection
        // or a land claim); anyone else's only with mobGriefing on, as with every other yautja block effect.
        if (mayChipBlock(result.getBlockPos())) {
            BlockBreakProgressManager.damage(level(), result.getBlockPos(), BLOCK_DAMAGE);
        }

        // A blade that does not break lodges in what it hit; only a break drops anything (the shard).
        if (random.nextFloat() < BREAK_CHANCE) {
            dropShard();
            discard();

            return;
        }

        lodge(result);
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        super.onHitEntity(result);

        if (level().isClientSide) {
            return;
        }

        if (result.getEntity() instanceof LivingEntity target && getOwner() != null) {
            // Damage scales with the thrower's tier (YautjaTier.scaleThrown); a player's throw is unchanged. Credited
            // as
            // thrown(this, owner) so kill credit is right and limb hitboxes can use the projectile's flight path.
            target.hurt(damageSources().thrown(this, getOwner()), YautjaTier.scaleThrown(getOwner(), DAMAGE));
        }

        // A blade cannot embed in a mob, so it drops, using the same break roll as a block hit.
        if (random.nextFloat() < BREAK_CHANCE) {
            dropShard();
        } else {
            dropBlade();
        }

        discard();
    }

    /** {@return whether this shuriken has stuck into something} */
    public boolean isLodged() {
        return entityData.get(LODGED);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LODGED, false);
    }

    /**
     * Sticks the shuriken where it hit: moves to the impact point, backed off the face so its light sample is in air,
     * then stops dead with gravity off. {@code hasImpulse} stops the client interpolating it onward.
     */
    private void lodge(BlockHitResult result) {
        // Move to the impact point first: onHitBlock fires when the movement ray crosses the block, while the entity is
        // still at its pre-move position.
        var hit = result.getLocation();
        var heading = getDeltaMovement().lengthSqr() > 1.0E-6 ? getDeltaMovement().normalize() : Vec3.ZERO;

        // Back off from the face rather than into it, so blockPosition() stays in the air block (a position inside
        // stone
        // renders black). The visual embed is done in SpinningItemRenderer.
        setPos(
            hit.x - heading.x * LODGE_BACKOFF,
            hit.y - heading.y * LODGE_BACKOFF,
            hit.z - heading.z * LODGE_BACKOFF
        );

        setDeltaMovement(Vec3.ZERO);
        setNoGravity(true);
        hasImpulse = true;
        entityData.set(LODGED, true);
    }

    /** Walk into a lodged shuriken to collect it. */
    @Override
    public void playerTouch(@NotNull net.minecraft.world.entity.player.Player player) {
        if (level().isClientSide || !isLodged() || isRemoved()) {
            return;
        }

        // A creative or yautja throw cost nothing, so collecting it gives nothing: the blade is just removed.
        if (creative) {
            playSound(net.minecraft.sounds.SoundEvents.ITEM_PICKUP, 0.2F, 1.8F);
            discard();

            return;
        }

        // The thrown stack itself, so a named or enchanted blade keeps its name and enchantments.
        var blade = getItem().isEmpty() ? new ItemStack(PredatorItems.SHURIKEN.get()) : getItem().copyWithCount(1);

        if (player.getInventory().add(blade)) {
            playSound(net.minecraft.sounds.SoundEvents.ITEM_PICKUP, 0.2F, 1.8F);
            discard();
        }
    }

    /**
     * Puts the intact blade on the ground: a copy of {@link #getItem()}, so a named or enchanted shuriken comes back as
     * itself.
     */
    private void dropBlade() {
        // One throw can only ever leave one blade.
        if (level().isClientSide || isRemoved() || dropped) {
            return;
        }

        dropped = true;

        // No break roll here: the caller decides once. dropBlade() always returns the intact blade, dropShard() always
        // leaves the shard. A free throw leaves nothing either way.
        if (creative) {
            return;
        }

        var stack = getItem().copy();

        if (stack.isEmpty()) {
            stack = new ItemStack(PredatorItems.SHURIKEN.get());
        }

        stack.setCount(1);
        drop(stack);
    }

    /** The blade broke: it drops the veritanium shard it was made from. Same one-drop guard as dropBlade. */
    private void dropShard() {
        if (level().isClientSide || isRemoved() || dropped) {
            return;
        }

        dropped = true;

        if (creative) {
            return;
        }

        drop(new ItemStack(PredatorItems.VERITANIUM_SHARD.get()));
    }

    /** Motionless, so it lands where it struck instead of skittering away from whoever wants it back. */
    private void drop(ItemStack stack) {
        var drop = new ItemEntity(level(), getX(), getY(), getZ(), stack);

        drop.setDeltaMovement(Vec3.ZERO);
        drop.setDefaultPickUpDelay();
        level().addFreshEntity(drop);
    }
}
