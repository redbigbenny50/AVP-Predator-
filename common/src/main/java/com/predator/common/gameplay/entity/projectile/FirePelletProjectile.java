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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

/**
 * The gauntlet's fire pellet, a small ghast fireball: flies straight, then drops, and ignites whatever it touches.
 * Deals {@link #IMPACT_DAMAGE} as thrown-projectile damage (which still hurts fire-resistant targets) plus vanilla
 * burning for {@link #BURN_SECONDS}. The dials are non-final so they can be hot-swapped.
 */
public class FirePelletProjectile extends ThrowableItemProjectile {

    /** Ticks of zero-gravity flight before it starts to drop. */
    public static int STRAIGHT_TICKS = 40;

    /** Gravity once it starts to fall; vanilla's arrow uses 0.05. */
    public static double FALL_GRAVITY = 0.05;

    /** On contact, as thrown-projectile damage. */
    public static float IMPACT_DAMAGE = 3.0F;

    /** Vanilla burning, which is 1 damage per second for ordinary targets. */
    public static int BURN_SECONDS = 3;

    /** Airborne lifetime cap, so a shot into the sky does not fly forever. */
    public static int MAX_FLIGHT_TICKS = 200;

    private static final Vector3f ORANGE = new Vector3f(1.0F, 0.5F, 0.1F);

    private static final Vector3f YELLOW = new Vector3f(1.0F, 0.85F, 0.2F);

    private static final Vector3f WHITE = new Vector3f(1.0F, 1.0F, 1.0F);

    public FirePelletProjectile(EntityType<? extends ThrowableItemProjectile> entityType, Level level) {
        super(entityType, level);
    }

    public FirePelletProjectile(Level level, LivingEntity shooter) {
        super(PredatorEntityTypes.FIRE_PELLET.get(), shooter, level);
    }

    @Override
    protected @NotNull Item getDefaultItem() {
        return PredatorItems.FIRE_PELLET.get();
    }

    /** Straight first, then a normal fall. ThrowableProjectile's 0.99 air drag applies throughout. */
    @Override
    protected double getDefaultGravity() {
        return tickCount < STRAIGHT_TICKS ? 0.0 : FALL_GRAVITY;
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide) {
            spawnTrail();
            return;
        }

        if (isInWater()) {
            fizzle();
            return;
        }

        if (tickCount > MAX_FLIGHT_TICKS) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        super.onHitEntity(result);

        if (level().isClientSide) {
            return;
        }

        var entity = result.getEntity();

        // The hit runs before vanilla moves the pellet, so it bursts where its flight met the mob, not a step short.
        var from = position();
        setPos(entity.getBoundingBox().inflate(0.3D).clip(from, from.add(getDeltaMovement())).orElse(entity.getBoundingBox().getCenter()));

        // Tech damage, not thrown: the gauntlet fires it (see YautjaTier.techDamage). A player's pellet is unchanged.
        var hurt = entity.hurt(damageSources().thrown(this, getOwner()), YautjaTier.scaleTech(getOwner(), IMPACT_DAMAGE));

        // Fire-immune mobs take the impact and nothing more. No fire either where the hit was refused (PvP off, a
        // teammate), or the burn would hurt them anyway.
        if (hurt && !entity.fireImmune()) {
            entity.igniteForSeconds(BURN_SECONDS);
        }

        burst();
        discard();
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        super.onHitBlock(result);

        if (level().isClientSide) {
            return;
        }

        // The burst goes on the face it struck, not where this tick's flight began.
        var face = result.getDirection();
        setPos(result.getLocation().add(face.getStepX() * 0.05D, face.getStepY() * 0.05D, face.getStepZ() * 0.05D));

        // Vanilla's own rule for where fire may exist: a flammable neighbour, or a solid top. A yautja's pellet lights
        // blocks only where mobs may grief (mobGriefing), like a blaze's fireball and every other yautja block effect.
        var firePos = result.getBlockPos().relative(result.getDirection());

        if (
            (getOwner() instanceof net.minecraft.world.entity.player.Player
                || level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING))
                && BaseFireBlock.canBePlacedAt(level(), firePos, result.getDirection())
        ) {
            level().setBlockAndUpdate(firePos, BaseFireBlock.getState(level(), firePos));
        }

        burst();
        discard();
    }

    /** Orange, yellow and white dust around the pellet, and a small flame trail a little way behind it. */
    private void spawnTrail() {
        var random = level().random;
        var motion = getDeltaMovement();

        for (var color : new Vector3f[] { ORANGE, YELLOW, WHITE }) {
            level().addParticle(
                new DustParticleOptions(color, 0.6F),
                getX() + (random.nextDouble() - 0.5) * 0.25,
                getY() + (random.nextDouble() - 0.5) * 0.25,
                getZ() + (random.nextDouble() - 0.5) * 0.25,
                0.0,
                0.0,
                0.0
            );
        }

        level().addParticle(
            ParticleTypes.SMALL_FLAME,
            getX() - motion.x * 0.5,
            getY() - motion.y * 0.5,
            getZ() - motion.z * 0.5,
            0.0,
            0.0,
            0.0
        );
    }

    private void burst() {
        // Both hit paths call this, so the impact is heard whether it struck a mob or a wall.
        level().playSound(null, getX(), getY(), getZ(), PredatorSoundEvents.PROJECTILE_PELLET_HIT.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);

        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 10, 0.15, 0.15, 0.15, 0.02);
            serverLevel.sendParticles(ParticleTypes.LAVA, getX(), getY(), getZ(), 2, 0.1, 0.1, 0.1, 0.0);
        }
    }

    private void fizzle() {
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 6, 0.1, 0.1, 0.1, 0.01);
        }

        level().playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.5F, 1.2F);
        discard();
    }
}
