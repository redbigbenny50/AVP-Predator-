package com.predator.common.gameplay.entity.projectile;

import com.predator.common.gameplay.entity.living.yautja.YautjaTier;
import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

/**
 * The plasma bow's bolt: a red charge that bursts on whatever it meets and burns through leaves. Extends
 * {@code AbstractArrow} for the flight and bow handling, with lodging, pickup and the drop suppressed.
 */
public class PlasmaBoltArrowProjectile extends AbstractArrow {

    /** Blocks per tick at a full draw. */
    public static final float LAUNCH_SPEED = 3.2F;

    /** Damage before the tech multiplier. */
    public static double BASE_DAMAGE = 6.0D;

    /** Full damage at full charge, half at the lowest. */
    private static final float MINIMUM_DAMAGE_SCALE = 0.5F;

    /** The tier-scaled damage before the draw is applied. */
    private double chargeBaseDamage;

    private static final Vector3f BURST_COLOUR = new Vector3f(0.94F, 0.16F, 0.16F);

    /**
     * A bolt that has met nothing by now bursts on its own: 5 seconds, 320 blocks at launch speed. With no gravity, a
     * missed bolt (or one stopped in water, see {@link #STALLED_SPEED_SQR}) would otherwise tick forever.
     */
    private static final int MAX_FLIGHT_TICKS = 100;

    /** Slower than half a block a tick (launch is 3.2): the bolt has been stopped, by water or anything else. */
    private static final double STALLED_SPEED_SQR = 0.25D;

    public PlasmaBoltArrowProjectile(EntityType<? extends PlasmaBoltArrowProjectile> entityType, Level level) {
        super(entityType, level);
        configure(null);
    }

    public PlasmaBoltArrowProjectile(Level level, LivingEntity shooter) {
        super(PredatorEntityTypes.PLASMA_BOLT_ARROW.get(), shooter, level, new ItemStack(PredatorItems.PLASMA_BOW.get()), null);
        configure(shooter);
    }

    /**
     * Scales the bolt's damage, not its speed, by how far the bow was drawn: half at the minimum, full at a complete
     * draw. It always flies at {@link #LAUNCH_SPEED}.
     */
    public void setChargeDamage(float power) {
        var scale = MINIMUM_DAMAGE_SCALE + (1.0F - MINIMUM_DAMAGE_SCALE) * Mth.clamp(power, 0.0F, 1.0F);

        // Scales the remembered base, not the field, so repeated calls don't compound.
        setBaseDamage(chargeBaseDamage * scale);
    }

    private void configure(LivingEntity shooter) {
        // Tech damage, not thrown: the bow supplies the charge, so tier means better equipment.
        chargeBaseDamage = YautjaTier.scaleTech(shooter, (float) BASE_DAMAGE);

        setBaseDamage(chargeBaseDamage);
        setSoundEvent(SoundEvents.GENERIC_EXTINGUISH_FIRE);

        // Never picked up: there is no bolt item to give back.
        pickup = Pickup.DISALLOWED;
    }

    /** A bolt is energy: it does not arc. */
    @Override
    protected double getDefaultGravity() {
        return 0.0D;
    }

    @Override
    protected @NotNull ItemStack getDefaultPickupItem() {
        return ItemStack.EMPTY;
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        // The hit runs before vanilla moves the arrow and an entity hit's location is only the mob's feet, so the burst
        // is placed where the flight met the mob. Worked out first: a refused hit reverses the arrow's velocity.
        var struck = result.getEntity();
        var from = position();
        var at = struck.getBoundingBox().inflate(0.3D).clip(from, from.add(getDeltaMovement())).orElse(struck.getBoundingBox().getCenter());

        // A true BASE_DAMAGE before tier scaling; see hitFlat.
        hitFlat(result);
        setPos(at);
        burst();
    }

    /**
     * Makes vanilla's arrow hit deal exactly {@code getBaseDamage()}. Vanilla deals ceil(speed x base), so the base is
     * set to intended / speed for the hit and then restored. The random crit bonus is suppressed too.
     */
    private void hitFlat(EntityHitResult result) {
        var intended = getBaseDamage();
        var speed = getDeltaMovement().length();
        var crit = isCritArrow();

        setBaseDamage(speed > 1.0E-3D ? intended / speed : intended);
        setCritArrow(false);

        try {
            super.onHitEntity(result);
        } finally {
            setBaseDamage(intended);
            setCritArrow(crit);
        }
    }

    /**
     * Burns through leaves (destroyed without drops, so it is not a harvesting tool) and stops on everything else, like
     * the plasma caster.
     */
    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        // Only where the shooter may break the leaves, as with the plasma caster's bolt; otherwise they stop it.
        if (
            !level().isClientSide
                && level().getBlockState(result.getBlockPos()).is(BlockTags.LEAVES)
                && PlasmaBoltProjectile.mayBurnLeaves(level(), getOwner(), result.getBlockPos())
        ) {
            level().destroyBlock(result.getBlockPos(), false);
            spawnBurstParticles(Vec3.atCenterOf(result.getBlockPos()), 4);

            return;
        }

        super.onHitBlock(result);
        burst();
    }

    /** No lodging: the bolt bursts and is gone. */
    private void burst() {
        if (!level().isClientSide) {
            spawnBurstParticles(position(), 12);
            // The hit sound plays only when it actually hits something and bursts.
            level()
                .playSound(
                    null,
                    blockPosition(),
                    PredatorSoundEvents.PLASMA_BOW_HIT.get(),
                    SoundSource.PLAYERS,
                    1.0F,
                    com.predator.common.gameplay.whip.WhipCord.variedPitch(random, 0.12F)
                );
        }

        discard();
    }

    private void spawnBurstParticles(Vec3 at, int count) {
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new DustParticleOptions(BURST_COLOUR, 1.4F), at.x, at.y, at.z, count, 0.18, 0.18, 0.18, 0.02);
            serverLevel.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, count / 3, 0.1, 0.1, 0.1, 0.01);
        }
    }

    /** A bolt that somehow lands expires rather than waiting to be picked up. */
    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide || isRemoved()) {
            return;
        }

        if (inGround || tickCount > MAX_FLIGHT_TICKS || getDeltaMovement().lengthSqr() < STALLED_SPEED_SQR) {
            burst();
        }
    }
}
