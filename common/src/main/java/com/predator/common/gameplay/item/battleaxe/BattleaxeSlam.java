package com.predator.common.gameplay.item.battleaxe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The battleaxe's ground slam, shared by the player and the yautja: a ring of dirt and stone particles and a strong
 * shove outward with boosted damage, to everyone in reach but the user's own side (see spares).
 */
public final class BattleaxeSlam {

    /** Radius in blocks. */
    public static double RADIUS = 4.0D;

    /** Horizontal shove at the centre, falling off to the rim. */
    public static double KNOCKBACK = 1.6D;

    /** Upward lift, so the shove reads as a blast rather than a push. */
    public static double LIFT = 0.45D;

    /** The slam's damage relative to one swing. */
    public static float DAMAGE_MULTIPLIER = 1.4F;

    private BattleaxeSlam() {
        throw new UnsupportedOperationException();
    }

    /** Performs the slam centred on {@code user}. {@code swingDamage} is one ordinary swing's damage. */
    public static void perform(ServerLevel level, LivingEntity user, float swingDamage) {
        var centre = user.position();
        var damage = swingDamage * DAMAGE_MULTIPLIER;
        var box = new AABB(centre, centre).inflate(RADIUS, 2.0D, RADIUS);

        for (
            var victim : level.getEntitiesOfClass(
                LivingEntity.class,
                box,
                living -> living != user && living.isAlive() && !spares(user, living)
            )
        ) {
            var offset = victim.position().subtract(centre);
            var distance = Math.sqrt(offset.x * offset.x + offset.z * offset.z);

            // The shock does not travel through walls, floors or ceilings: only what the user can see is hit.
            if (distance > RADIUS || !user.hasLineOfSight(victim)) {
                continue;
            }

            victim.hurt(user.damageSources().mobAttack(user), damage);

            // Outward from the slam, strongest at the centre. A victim exactly on the user is pushed along the user's
            // facing.
            var away = distance < 1.0E-3D
                ? user.getLookAngle().multiply(1, 0, 1).normalize()
                : new Vec3(offset.x / distance, 0, offset.z / distance);
            var strength = KNOCKBACK * (1.0D - 0.5D * (distance / RADIUS));

            // After the hurt, or vanilla's own hit knockback overwrites it.
            victim.setDeltaMovement(away.x * strength, LIFT, away.z * strength);
            victim.hurtMarked = true;
        }

        burst(level, user);
        level.playSound(null, user.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.9F, 0.7F);
    }

    /**
     * Who the slam leaves alone: the user's own side, the way the other area attacks choose. Anyone's mount and fellow
     * riders, and anything on the user's team. A player's own tamed animals and horses. For a yautja: other yautja (or
     * the struck one turns on the slammer and calls the clan in), worshippers, netted, captured or shackled prey, and
     * anything it may not attack.
     */
    private static boolean spares(LivingEntity user, LivingEntity victim) {
        if (user.isPassengerOfSameVehicle(victim) || victim.isAlliedTo(user)) {
            return true;
        }

        if (user instanceof net.minecraft.world.entity.player.Player) {
            return victim instanceof net.minecraft.world.entity.OwnableEntity owned && user.getUUID().equals(owned.getOwnerUUID());
        }

        return victim instanceof com.predator.common.gameplay.entity.living.yautja.Yautja
            || com.predator.common.gameplay.entity.living.yautja.util.YautjaPredicates.isWorshipper(victim)
            || com.predator.common.gameplay.net.PredatorNet.isNetted(victim)
            || com.predator.common.gameplay.net.PredatorNet.isCaptured(victim)
            || com.predator.common.gameplay.shackle.Shackles.isShackled(victim)
            || !user.canAttack(victim);
    }

    /**
     * Throws up the ground in a ring. The particles are the block beneath each point, so grass throws grass and sand
     * throws sand without a block list.
     */
    private static void burst(ServerLevel level, LivingEntity user) {
        var centre = user.position();

        for (var ring = 1; ring <= (int) RADIUS; ring++) {
            var points = 10 + ring * 6;

            for (var i = 0; i < points; i++) {
                var angle = (Math.PI * 2 * i) / points;
                var x = centre.x + Math.cos(angle) * ring;
                var z = centre.z + Math.sin(angle) * ring;
                var ground = BlockPos.containing(x, centre.y - 0.5D, z);
                var state = level.getBlockState(ground);

                if (state.isAir()) {
                    continue;
                }

                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), x, centre.y + 0.1D, z, 6, 0.2D, 0.1D, 0.2D, 0.35D);
            }
        }
    }
}
