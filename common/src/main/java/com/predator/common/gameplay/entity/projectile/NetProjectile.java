package com.predator.common.gameplay.entity.projectile;

import com.predator.common.gameplay.net.PredatorNet;
import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.NotNull;

/**
 * The net fired from a yautja's gauntlet. Catching a mob only immobilises it; dragging and tethering belong to the
 * capture chain. Every terminal path discards the net itself: nothing in the throwable hierarchy does it on impact.
 */
public class NetProjectile extends ThrowableItemProjectile implements LeafPiercing {

    public NetProjectile(EntityType<? extends ThrowableItemProjectile> entityType, Level level) {
        super(entityType, level);
    }

    public NetProjectile(Level level, LivingEntity thrower) {
        super(PredatorEntityTypes.NET.get(), thrower, level);

        this.recoverable = !(thrower instanceof com.predator.common.gameplay.entity.living.yautja.Yautja);
    }

    @Override
    protected @NotNull Item getDefaultItem() {
        return PredatorItems.NET.get();
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        super.onHitEntity(result);

        if (level().isClientSide) {
            return;
        }

        // The hit runs before vanilla moves the net, so it lands where its flight met the mob, not a step short.
        var struck = result.getEntity();
        var from = position();
        setPos(struck.getBoundingBox().inflate(0.3D).clip(from, from.add(getDeltaMovement())).orElse(struck.getBoundingBox().getCenter()));

        // PredatorNet.canBeNetted decides who can be netted (players included, so do not test for Mob here).
        if (result.getEntity() instanceof LivingEntity living && PredatorNet.canBeNetted(living)) {
            PredatorNet.capture(living);
            splat(PredatorSoundEvents.PROJECTILE_NET_CATCH.get());
        } else {
            // A refused target still drops the net, so the thrower can pick it up again.
            dropAsItem();
        }

        discard();
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        super.onHitBlock(result);

        if (!level().isClientSide) {
            // Dropped just off the face it struck, not where this tick's flight began.
            var face = result.getDirection();
            setPos(result.getLocation().add(face.getStepX() * 0.05D, face.getStepY() * 0.05D, face.getStepZ() * 0.05D));
            dropAsItem();
            splat(SoundEvents.LEASH_KNOT_BREAK);
        }

        discard();
    }

    /** Server-side spawn so everyone nearby sees it. */
    private void splat(net.minecraft.sounds.SoundEvent sound) {
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 12, 0.25, 0.25, 0.25, 0.0);
            serverLevel.playSound(null, getX(), getY(), getZ(), sound, SoundSource.NEUTRAL, 0.8F, 1.0F);
        }
    }

    private void dropAsItem() {
        // A yautja's nets are infinite, so its nets are never recovered as items.
        if (!recoverable) {
            return;
        }

        spawnAtLocation(new ItemStack(PredatorItems.NET.get()));
    }

    /** False for a net thrown by a yautja. Saved, so a net mid-flight across a reload keeps it. */
    private boolean recoverable = true;

    private static final String RECOVERABLE_TAG = "Recoverable";

    @Override
    public void addAdditionalSaveData(@NotNull net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(RECOVERABLE_TAG, recoverable);
    }

    @Override
    public void readAdditionalSaveData(@NotNull net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // Missing on older saves: default to recoverable.
        this.recoverable = !tag.contains(RECOVERABLE_TAG) || tag.getBoolean(RECOVERABLE_TAG);
    }
}
