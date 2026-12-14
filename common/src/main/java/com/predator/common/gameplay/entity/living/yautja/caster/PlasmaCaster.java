package com.predator.common.gameplay.entity.living.yautja.caster;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.util.YautjaPredicates;
import com.predator.common.registry.tag.PredatorItemTags;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Tuning for the shoulder plasma caster, plus the maths the goal, the bolt and the animator share.
 * <p>
 * Honor rule: a yautja only brings it out when the fight is already unfair; {@link #shouldDeploy} alone decides that.
 * The caster clips animate only {@code gCasterMount}, {@code gCasterArm} and {@code gCaster} on their own track, so a
 * yautja mid-melee can genuinely shoot someone else at the same time.
 */
public final class PlasmaCaster {

    // Timing: each figure is the clip length rounded up to whole ticks, so a state never ends mid-animation.

    /** {@code caster.aim} is 0.5s. */
    public static final int DEPLOY_TICKS = 10;

    /** {@code caster.disarm} is 0.5s. */
    public static final int DISARM_TICKS = 10;

    /** About 2 seconds to charge, with the blue and white particles running the whole time. */
    public static final int CHARGE_TICKS = 40;

    /** {@code caster.shoot} is 0.375s = 7.5 ticks. Eight lets it finish before {@code caster.ready} resumes. */
    public static final int FIRE_TICKS = 8;

    /** Barrel cooling before the next charge starts. Full cycle is 40 + 8 + 20 = 68 ticks, a shot every ~3.4s. */
    public static final int RECOVERY_TICKS = 20;

    // Engagement envelope

    /** Working range. The sniper reaches 128, but the yautja chooses to fire within about 32. */
    public static final double MAX_RANGE = 32.0;

    /**
     * Below this the caster comes down and the fight goes to melee and thrown weapons. Larger than melee reach so the
     * switch happens before contact.
     */
    public static final double DISENGAGE_RANGE = 7.0;

    /** How many hostiles nearby count as "greatly outnumbered". */
    public static final int SWARM_COUNT = 3;

    /**
     * The radius the outnumbering is judged over - closer in than the firing envelope, because it is about pressure.
     */
    public static final double SWARM_RADIUS = 16.0;

    /**
     * Maximum health that counts as the toughest opponents (praetorian, crusher). Players sit at 20, so this never
     * fires on people.
     */
    public static final float HEAVY_PREY_HEALTH = 100.0F;

    /** How wide the caster can traverse before a target is simply out of its arc. */
    public static final float AIM_YAW_LIMIT = 100.0F;

    public static final float AIM_PITCH_LIMIT = 60.0F;

    /** A flyer overhead is worth craning for: the arm reaches nearly straight up for one. */
    public static final float AIRBORNE_PITCH_LIMIT = 80.0F;

    /** Clear air below a player before they count as up out of reach rather than mid-jump. */
    public static final double AIRBORNE_CLEARANCE = 3.0;

    /** Dropping faster than this per tick is a fall, not a hover. */
    public static final double FALLING_SPEED = 0.4;

    /** Higher than the yautja by this much and it counts as above it - on a roof, a ledge, a pillar. */
    public static final double ABOVE_HEIGHT = 3.0;

    /** The yautja's chain-whip reach (YautjaWhipGoal.MAX_RANGE). */
    public static final double WHIP_RANGE = 20.0;

    /**
     * {@return whether the chain whip should take this target instead of the caster} A flyer (see
     * {@link #isOutOfReach}) or anything {@link #ABOVE_HEIGHT} above it, within {@link #WHIP_RANGE}, in sight, while it
     * carries a whip that is ready (or already grappling) and is not wielding a battleaxe. While the whip is cooling
     * down the caster is free to shoot.
     */
    public static boolean isWhipTarget(Yautja yautja, LivingEntity target) {
        if (!isOutOfReach(target) && target.getY() - yautja.getY() < ABOVE_HEIGHT) {
            return false;
        }

        if (
            !yautja.mayUseWeapons() || !yautja.hasAmmo(com.predator.common.registry.init.item.PredatorItems.CHAIN_WHIP.get())
                || yautja.getMainHandItem().getItem() instanceof com.predator.common.gameplay.item.battleaxe.BattleaxeItem
        ) {
            return false;
        }

        if (yautja.distanceToSqr(target) > WHIP_RANGE * WHIP_RANGE || !yautja.getSensing().hasLineOfSight(target)) {
            return false;
        }

        return com.predator.common.gameplay.whip.WhipGrapple.isGrappling(yautja) || yautja.tickCount >= yautja.getWhipReadyTick();
    }

    /**
     * {@return whether this is a player up in the air out of a yautja's reach} Elytra or creative-style flight, or held
     * up some other way with at least {@link #AIRBORNE_CLEARANCE} blocks of air below and not falling. Fall speed is
     * read from y - yo: the server only gets positions, so a ServerPlayer's delta movement is not their real velocity.
     */
    public static boolean isOutOfReach(LivingEntity target) {
        if (!(target instanceof net.minecraft.world.entity.player.Player player)) {
            return false;
        }

        if (player.isFallFlying() || player.getAbilities().flying) {
            return true;
        }

        if (player.onGround() || player.isInWater() || player.onClimbable() || player.getY() - player.yo < -FALLING_SPEED) {
            return false;
        }

        var below = player.level()
            .clip(
                new net.minecraft.world.level.ClipContext(
                    player.position(),
                    player.position().subtract(0.0, AIRBORNE_CLEARANCE, 0.0),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.ANY,
                    player
                )
            );

        return below.getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    /** Target re-selection cadence. Every tick is wasted work; the caster is not a twitch weapon. */
    public static final int SCAN_INTERVAL_TICKS = 10;

    // The bolt

    /**
     * Damage. For scale, avp_human's sniper does 30 every 30 ticks and the pulse rifle 6 every 10: 21 on a 68-tick
     * cycle is a heavy hit that loses a straight damage race - the caster levels a fight, it does not win one alone.
     */
    public static final float BOLT_DAMAGE = 21.0F;

    /**
     * Blocks per tick: 3.0 = 60 blocks a second, a fully drawn arrow. Shared with the hand caster; the yautja's lead
     * aim reads it. Safe for hits: a ThrowableProjectile sweeps its whole move each tick, so it cannot skip a target.
     */
    public static final double BOLT_SPEED = 3.0;

    /** Blocks between trail puffs; each tick's path is filled at this spacing so the trail stays solid. */
    private static final double TRAIL_SPACING = 1.8D;

    /** Ticks. At the speed above this covers well past {@link #MAX_RANGE}, so nothing expires mid-flight in range. */
    public static final int BOLT_LIFETIME_TICKS = 60;

    // Muzzle

    /**
     * Where the barrel sits, from the {@code gBarrel} pivot [3.53, 34.8, 8.88] (16 units to the block): 0.22 to the
     * entity's left (+x in this model) and 2.175 up. Forward is 0: the pivot is the folded bind pose, and a small
     * forward error is invisible since the bolt is aimed at its target.
     */
    public static final double MUZZLE_UP = 2.175;

    public static final double MUZZLE_LEFT = 0.221;

    public static final double MUZZLE_FORWARD = 0.0;

    /** Particle sizes. {@code DustParticleOptions} takes a scale where 1.0 is already a chunky cube. */
    private static final float CHARGE_PARTICLE_SIZE = 0.4F;

    /** Blocks. How wide the charge cloud starts - tight enough to sit on the gun, not on the head. */
    private static final double CHARGE_SPREAD_START = 0.16;

    /** And how tight it draws in by the moment of firing. */
    private static final double CHARGE_SPREAD_END = 0.05;

    private static final float FLASH_PARTICLE_SIZE = 1.1F;

    private static final float TRAIL_PARTICLE_SIZE = 0.3F;

    /** Density is what makes the streak readable; the size stays small. */
    private static final int TRAIL_PARTICLE_COUNT = 6;

    /** A slightly wider scatter reads as a glow around the bolt rather than a dotted line through it. */
    private static final double TRAIL_PARTICLE_SPREAD = 0.09D;

    private static final float IMPACT_PARTICLE_SIZE = 1.0F;

    /** Ice blue, matched by eye to {@code plasma_bolt.png}. */
    private static final Vector3f ICE_BLUE = new Vector3f(0.42F, 0.78F, 1.0F);

    private static final Vector3f WHITE = new Vector3f(0.90F, 0.97F, 1.0F);

    private PlasmaCaster() {
        throw new UnsupportedOperationException();
    }

    // Geometry

    /** {@return the world position the bolt leaves from and the charge particles gather at} */
    public static Vec3 muzzlePosition(Yautja yautja) {
        var bodyYawRadians = yautja.yBodyRot * Mth.DEG_TO_RAD;
        var sin = Mth.sin(bodyYawRadians);
        var cos = Mth.cos(bodyYawRadians);

        // Body yaw 0 faces +z in world space, and the entity's left is then -x.
        var forwardX = -sin * MUZZLE_FORWARD;
        var forwardZ = cos * MUZZLE_FORWARD;

        // At yaw 0 an entity faces +Z, so its left points +X: the left vector is (cos, sin).
        var leftX = cos * MUZZLE_LEFT;
        var leftZ = sin * MUZZLE_LEFT;

        return new Vec3(
            yautja.getX() + forwardX + leftX,
            yautja.getY() + MUZZLE_UP,
            yautja.getZ() + forwardZ + leftZ
        );
    }

    /** {@return the point on a target the caster aims for - centre mass, not the feet} */
    public static Vec3 aimPointOn(LivingEntity target) {
        return new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ());
    }

    /** {@return whether the target sits inside the arc the caster arm can actually traverse to} */
    public static boolean isWithinArc(Yautja yautja, LivingEntity target) {
        var muzzle = muzzlePosition(yautja);
        var toTarget = aimPointOn(target).subtract(muzzle);
        var horizontal = Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z);

        var yaw = (float) (Mth.atan2(toTarget.z, toTarget.x) * Mth.RAD_TO_DEG) - 90.0F;
        var pitch = (float) (-(Mth.atan2(toTarget.y, horizontal) * Mth.RAD_TO_DEG));

        return Math.abs(Mth.wrapDegrees(yaw - yautja.yBodyRot)) <= AIM_YAW_LIMIT
            && Math.abs(pitch) <= (isOutOfReach(target) ? AIRBORNE_PITCH_LIMIT : AIM_PITCH_LIMIT);
    }

    /** {@return the world yaw, in degrees, from the muzzle to this target} */
    public static float aimYawTo(Yautja yautja, LivingEntity target) {
        var toTarget = aimPointOn(target).subtract(muzzlePosition(yautja));
        return (float) (Mth.atan2(toTarget.z, toTarget.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    /** {@return the pitch, in degrees, from the muzzle to this target - positive is downward, as vanilla has it} */
    public static float aimPitchTo(Yautja yautja, LivingEntity target) {
        var toTarget = aimPointOn(target).subtract(muzzlePosition(yautja));
        var horizontal = Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z);
        return (float) (-(Mth.atan2(toTarget.y, horizontal) * Mth.RAD_TO_DEG));
    }

    // The honor rule

    /**
     * {@return whether this yautja is in a fight that justifies the caster} Any one of: outnumbered
     * ({@link #SWARM_COUNT}+ hostiles within {@link #SWARM_RADIUS}); matched (something carries a
     * {@link PredatorItemTags#CASTER_WORTHY_WEAPONS} weapon, or is a sentry turret); outmatched (something with
     * {@link #HEAVY_PREY_HEALTH}+ max health); or a player flying out of reach that the whip will not take. Every
     * candidate must still pass {@link YautjaPredicates#isValidTarget}.
     */
    public static boolean shouldDeploy(Yautja yautja) {
        var nearby = yautja.level()
            .getEntitiesOfClass(
                LivingEntity.class,
                yautja.getBoundingBox().inflate(MAX_RANGE),
                candidate -> candidate != yautja && YautjaPredicates.isValidTarget(yautja, candidate)
            );

        var crowd = 0;

        for (var candidate : nearby) {
            // A player hovering or flying out of reach (jetpack, elytra) gets the caster, unless the whip takes them.
            if (isOutOfReach(candidate) && !isWhipTarget(yautja, candidate)) {
                return true;
            }

            if (candidate.distanceToSqr(yautja) <= SWARM_RADIUS * SWARM_RADIUS) {
                crowd++;

                if (crowd >= SWARM_COUNT) {
                    return true;
                }
            }

            if (isCarryingHeavyWeapon(candidate) || isSentryTurret(candidate)) {
                return true;
            }

            if (candidate.getMaxHealth() >= HEAVY_PREY_HEALTH) {
                return true;
            }
        }

        return false;
    }

    /** Main hand or off hand - a marine with the smartgun slung still counts. */
    public static boolean isCarryingHeavyWeapon(LivingEntity candidate) {
        return candidate.getMainHandItem().is(PredatorItemTags.CASTER_WORTHY_WEAPONS)
            || candidate.getOffhandItem().is(PredatorItemTags.CASTER_WORTHY_WEAPONS);
    }

    /**
     * Matched by registry id, not class: avp_human is {@code modCompileOnly} here, so a hard class reference would
     * break without it.
     */
    public static boolean isSentryTurret(LivingEntity candidate) {
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(candidate.getType());
        return "avp_human".equals(key.getNamespace()) && key.getPath().contains("sentry_turret");
    }

    // Particles

    /**
     * The charge tell: blue and white gathering at the barrel before the shot. Vanilla particle types, so shader packs
     * draw them through their own pipeline.
     */
    public static void spawnChargeParticles(ServerLevel level, Vec3 muzzle, float progress) {
        // Keep the spread tight so the cloud sits on the gun, not the whole upper body.
        var spread = CHARGE_SPREAD_START - (CHARGE_SPREAD_START - CHARGE_SPREAD_END) * progress;
        var count = 1 + Math.round(progress * 2.0F);

        level.sendParticles(
            new DustParticleOptions(ICE_BLUE, CHARGE_PARTICLE_SIZE + progress * 0.2F),
            muzzle.x,
            muzzle.y,
            muzzle.z,
            count,
            spread,
            spread,
            spread,
            0.0
        );

        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, muzzle.x, muzzle.y, muzzle.z, 1, spread, spread, spread, 0.0);

        if (progress > 0.6F) {
            level.sendParticles(ParticleTypes.END_ROD, muzzle.x, muzzle.y, muzzle.z, 1, 0.1, 0.1, 0.1, 0.0);
        }
    }

    /** The flash as the bolt leaves. */
    public static void spawnMuzzleFlash(ServerLevel level, Vec3 muzzle) {
        level.sendParticles(new DustParticleOptions(WHITE, FLASH_PARTICLE_SIZE), muzzle.x, muzzle.y, muzzle.z, 8, 0.14, 0.14, 0.14, 0.0);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, muzzle.x, muzzle.y, muzzle.z, 10, 0.1, 0.1, 0.1, 0.35);
    }

    /**
     * Lays the trail along one tick of flight, from {@code from} to {@code to}, one puff every {@link #TRAIL_SPACING}
     * blocks and always one at {@code to}, so a fast bolt leaves a solid line rather than dots.
     */
    public static void spawnBoltTrailAlong(ServerLevel level, Vec3 from, Vec3 to) {
        var step = to.subtract(from);
        var length = step.length();
        var puffs = Math.max(1, (int) Math.ceil(length / TRAIL_SPACING));

        for (var i = 1; i <= puffs; i++) {
            spawnBoltTrail(level, from.add(step.scale((double) i / puffs)));
        }
    }

    /**
     * One trail puff. Runs once per tick per bolt for {@link #BOLT_LIFETIME_TICKS} ticks, so
     * {@value #TRAIL_PARTICLE_COUNT} particles is a real per-shot cost; density, not size, keeps it visible.
     */
    public static void spawnBoltTrail(ServerLevel level, Vec3 position) {
        // Ice blue only, and smaller than the 0.73-block bolt model.
        level.sendParticles(
            new DustParticleOptions(ICE_BLUE, TRAIL_PARTICLE_SIZE),
            position.x,
            position.y,
            position.z,
            TRAIL_PARTICLE_COUNT,
            TRAIL_PARTICLE_SPREAD,
            TRAIL_PARTICLE_SPREAD,
            TRAIL_PARTICLE_SPREAD,
            0.0
        );
    }

    /** The burst on contact. No explosion, fire or extra knockback, so it is safe up close. */
    public static void spawnImpact(ServerLevel level, Vec3 position) {
        level.sendParticles(
            new DustParticleOptions(ICE_BLUE, IMPACT_PARTICLE_SIZE),
            position.x,
            position.y,
            position.z,
            18,
            0.26,
            0.26,
            0.26,
            0.0
        );
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, position.x, position.y, position.z, 18, 0.2, 0.2, 0.2, 0.4);
        level.sendParticles(ParticleTypes.END_ROD, position.x, position.y, position.z, 6, 0.15, 0.15, 0.15, 0.05);
    }
}
