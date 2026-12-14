package com.predator.common.gameplay.whip;

import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * The lash: the cord in flight during a left-click swing, an entity so every client sees it without extra packets. Each
 * tick it samples the same {@link WhipCord#pointAt} the renderer draws and damages anything within
 * {@link WhipTuning#LASH_HIT_RADIUS} of the cord, once per entity per swing. Removes itself when the swing ends.
 */
public class WhipLashEntity extends Entity {

    private static final EntityDataAccessor<Integer> OWNER_ID =
        SynchedEntityData.defineId(WhipLashEntity.class, EntityDataSerializers.INT);

    private final Set<Integer> alreadyHit = new HashSet<>();

    private ItemStack weapon = ItemStack.EMPTY;

    public WhipLashEntity(EntityType<? extends WhipLashEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public WhipLashEntity(Level level, LivingEntity owner, ItemStack weapon) {
        this(PredatorEntityTypes.WHIP_LASH.get(), level);
        this.weapon = weapon.copy();
        setPos(owner.getX(), owner.getY(), owner.getZ());
        entityData.set(OWNER_ID, owner.getId());
    }

    public @Nullable LivingEntity owner() {
        return level().getEntity(entityData.get(OWNER_ID)) instanceof LivingEntity living ? living : null;
    }

    @Override
    public void tick() {
        super.tick();

        var owner = owner();

        if (owner == null || !owner.isAlive() || tickCount > WhipTuning.LASH_TICKS) {
            // The cord is home: the "rewrapping" moment, which only the entity knows.
            if (!level().isClientSide && tickCount > WhipTuning.LASH_TICKS) {
                coil();
            }

            discard();

            return;
        }

        // Ride the owner: the cord leaves the hand wherever the hand is.
        setPos(owner.getX(), owner.getY(), owner.getZ());

        var progress = WhipCord.progress(tickCount, 0.0F);

        if (level().isClientSide) {
            return;
        }

        var origin = WhipCord.openHandOrigin(owner);
        var direction = owner.getViewVector(1.0F);
        var side = direction.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();

        sampleHits(owner, origin, direction, side, progress);

        if (WhipCord.isSnapping(progress)) {
            crack(WhipCord.pointAt(origin, direction, side, progress, 1.0D));
        }
    }

    /**
     * Walks the cord from the hand out and damages whatever it touches, once each. The cord stops at the first block in
     * its way (checked segment by segment from the owner's eyes, like the chem thrower's open-line check), and a mob is
     * only hit if nothing solid stands between the cord and it, so the lash never hits through a wall, door or floor.
     */
    private void sampleHits(LivingEntity owner, Vec3 origin, Vec3 direction, Vec3 side, float progress) {
        var previous = owner.getEyePosition();

        for (var i = 0; i <= WhipCord.SEGMENTS; i++) {
            var along = i / (double) WhipCord.SEGMENTS;
            var point = WhipCord.pointAt(origin, direction, side, progress, along);

            if (blocked(owner, previous, point)) {
                return;
            }

            previous = point;

            if (i == 0) {
                // The hand itself: only checks the eyes-to-hand leg, as before nothing is struck at the grip.
                continue;
            }

            var box = net.minecraft.world.phys.AABB.ofSize(
                point,
                WhipTuning.LASH_HIT_RADIUS * 2,
                WhipTuning.LASH_HIT_RADIUS * 2,
                WhipTuning.LASH_HIT_RADIUS * 2
            );

            for (var victim : level().getEntitiesOfClass(LivingEntity.class, box)) {
                if (victim == owner || !victim.isAlive() || alreadyHit.contains(victim.getId())) {
                    continue;
                }

                // Clamped into the mob's box: the nearest part of it to the cord must be in the open from here.
                var bounds = victim.getBoundingBox();
                var nearest = new Vec3(
                    net.minecraft.util.Mth.clamp(point.x, bounds.minX, bounds.maxX),
                    net.minecraft.util.Mth.clamp(point.y, bounds.minY, bounds.maxY),
                    net.minecraft.util.Mth.clamp(point.z, bounds.minZ, bounds.maxZ)
                );

                if (blocked(owner, point, nearest)) {
                    continue;
                }

                alreadyHit.add(victim.getId());

                hit(owner, victim, (float) along);
            }
        }
    }

    /** {@return whether a solid block stands on the straight line between the two points} */
    private boolean blocked(LivingEntity owner, Vec3 from, Vec3 to) {
        if (from.distanceToSqr(to) < 1.0E-6D) {
            return false;
        }

        return level().clip(
            new net.minecraft.world.level.ClipContext(
                from,
                to,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                owner
            )
        ).getType() != net.minecraft.world.phys.HitResult.Type.MISS;
    }

    /**
     * Uses the owner's attack damage source and doHurtTarget-style enchantment handling, so sword enchantments such as
     * Fire Aspect apply.
     */
    private void hit(LivingEntity owner, LivingEntity victim, float alongCord) {
        var damage = WhipTuning.LASH_DAMAGE + WhipTuning.LASH_TIP_BONUS * alongCord;
        var source = owner instanceof net.minecraft.world.entity.player.Player player
            ? level().damageSources().playerAttack(player)
            : level().damageSources().mobAttack(owner);

        if (level() instanceof ServerLevel serverLevel) {
            damage += EnchantmentHelper.modifyDamage(serverLevel, weapon, victim, source, 0.0F);
            EnchantmentHelper.doPostAttackEffectsWithItemSource(serverLevel, victim, source, weapon);
        }

        if (victim.hurt(source, damage) && level() instanceof ServerLevel) {
            wearEdge(owner);
        }

        sparks(victim.position().add(0.0D, victim.getBbHeight() * 0.5D, 0.0D), 8);
        level().playSound(null, victim.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.7F, 1.3F);
    }

    /**
     * A lash hit gets the Metalsmith's edge bonus, so it wears the edge too. The lash holds a copy of the whip, so the
     * wear goes on the whip still in the owner's hand, and the copy is refreshed so the rest of this lash matches it.
     */
    private void wearEdge(LivingEntity owner) {
        var edge = com.predator.common.gameplay.workstation.sharpen.Sharpening.edgeOf(weapon);

        if (edge == null) {
            return;
        }

        // Matched on item and edge only: the swing takes a point of durability after this copy was made.
        for (var hand : net.minecraft.world.InteractionHand.values()) {
            var held = owner.getItemInHand(hand);

            if (held.is(weapon.getItem()) && edge.equals(com.predator.common.gameplay.workstation.sharpen.Sharpening.edgeOf(held))) {
                com.predator.common.gameplay.workstation.sharpen.Sharpening.onHit(held);
                weapon = held.copy();
                return;
            }
        }

        com.predator.common.gameplay.workstation.sharpen.Sharpening.onHit(weapon);
    }

    /** The crack at full extension: the sound and a burst of sparks, both at the tip rather than the player. */
    private void crack(Vec3 tip) {
        level()
            .playSound(
                null,
                tip.x,
                tip.y,
                tip.z,
                PredatorSoundEvents.WHIP_CRACK.get(),
                SoundSource.PLAYERS,
                1.0F,
                WhipCord.variedPitch(random, WhipTuning.SOUND_PITCH_SPREAD)
            );
        sparks(tip, 14);
    }

    /**
     * The coil sound at the end of the swing, from the entity's last tick since only it knows when the cord is home.
     */
    private void coil() {
        var owner = owner();

        if (owner != null) {
            level().playSound(
                null,
                owner.getX(),
                owner.getY(),
                owner.getZ(),
                PredatorSoundEvents.WHIP_EQUIP.get(),
                SoundSource.PLAYERS,
                0.8F,
                WhipCord.variedPitch(random, WhipTuning.SOUND_PITCH_SPREAD * 0.5F)
            );
        }
    }

    /** Orange and white spark particles. */
    private void sparks(Vec3 at, int count) {
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, count, 0.15, 0.15, 0.15, 0.12);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, count / 2, 0.1, 0.1, 0.1, 0.05);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        builder.define(OWNER_ID, 0);
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.nbt.@NotNull CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(net.minecraft.nbt.@NotNull CompoundTag tag) {}

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096.0D;
    }
}
