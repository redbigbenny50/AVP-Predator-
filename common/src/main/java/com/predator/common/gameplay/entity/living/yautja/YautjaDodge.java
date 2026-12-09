package com.predator.common.gameplay.entity.living.yautja;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A yautja's dodges: a roll clear of a blast, rocket or heavy blow, and a sidestep from melee and ranged hits. A dodged
 * hit is negated, except an explosion, which is only cut to 40%. The roll answers big single hits that the hurt window
 * (which limits rate) cannot.
 */
public final class YautjaDodge {

    /** The dodge cooldown: a random 3 to 6 seconds, re-rolled after every dodge so it cannot be timed. */
    public static final int MIN_COOLDOWN_TICKS = 60;

    public static final int MAX_COOLDOWN_TICKS = 120;

    /** {@return a fresh cooldown, MIN to MAX inclusive} */
    public static int rollCooldown(net.minecraft.util.RandomSource random) {
        return MIN_COOLDOWN_TICKS + random.nextInt(MAX_COOLDOWN_TICKS - MIN_COOLDOWN_TICKS + 1);
    }

    /** How long the roll owns the body. Matches the 1 second {@code evade.roll} clip. */
    public static final int ROLL_TICKS = 20;

    /** The share of a dodged explosion's damage still taken (60% absorbed). */
    public static final float EXPLOSION_DAMAGE_TAKEN = 0.4F;

    /** How far the roll throws the yautja sideways. The sudden shift is the disorientation; no effect is applied. */
    private static final double ROLL_DISTANCE = 2.2;

    /** Upward component, so the roll clears low obstacles instead of scraping into them. */
    private static final double ROLL_LIFT = 0.28;

    /** Blocks squared. Inside this a live explosive counts as a threat even if it is sitting still. */
    private static final double SETTLED_EXPLOSIVE_RADIUS_SQR = 25.0;

    private YautjaDodge() {
        throw new UnsupportedOperationException();
    }

    /** {@return whether this damage is something a yautja can roll away from: an explosion or a melee hit} */
    public static boolean isDodgeable(Yautja yautja, DamageSource source) {
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            return true;
        }

        // Melee from any living attacker, player or mob, whatever damage type its mod uses (see isMeleeHit).
        if (isMeleeHit(source)) {
            return true;
        }

        return isRangedHit(yautja, source);
    }

    /**
     * Raw damage at which a single hit counts as heavy and is rolled from rather than sidestepped. Six hearts: a
     * battleaxe swing, a sniper round, a big crit. Explosions always count.
     */
    public static final float HEAVY_HIT_DAMAGE = 12.0F;

    /**
     * {@return whether this hit is heavy enough to roll from} Judged on the raw amount, before armour and other
     * reductions: the weight of the blow it sees coming.
     */
    public static boolean isHeavy(DamageSource source, float amount) {
        return source.is(DamageTypeTags.IS_EXPLOSION) || amount >= HEAVY_HIT_DAMAGE;
    }

    /**
     * {@return whether this is a melee blow a yautja can sidestep} Struck directly (no projectile between) by a living
     * attacker - player or mob, any damage type - and not thorns or a blast.
     */
    public static boolean isMeleeHit(DamageSource source) {
        return source.getEntity() instanceof LivingEntity
            && source.getDirectEntity() == source.getEntity()
            && !source.is(net.minecraft.world.damagesource.DamageTypes.THORNS)
            && !source.is(DamageTypeTags.IS_EXPLOSION);
    }

    /** avp_human's bullet damage type, the same key YautjaHonor reads. */
    private static final net.minecraft.resources.ResourceLocation HUMAN_BULLET =
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_human", "bullet");

    /**
     * {@return whether this is a ranged hit a yautja can sidestep} Any projectile, avp_human's hitscan bullets, or TACZ
     * / Point Blank gunfire, but only with an attacker behind it (a dispenser arrow has nobody to dodge).
     */
    public static boolean isRangedHit(Yautja yautja, DamageSource source) {
        if (source.getEntity() == null || source.is(DamageTypeTags.IS_EXPLOSION)) {
            return false;
        }

        if (source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile) {
            return true;
        }

        if (source.typeHolder().unwrapKey().map(key -> key.location().equals(HUMAN_BULLET)).orElse(false)) {
            return true;
        }

        return com.predator.compatibility.guns.GunDamageParity.isThirdPartyGunfire(yautja, source);
    }

    /** Sideways speed of the sidestep; carries the yautja about two blocks, clear of a swing or a shot line. */
    private static final double SIDESTEP_PUSH = 0.62D;

    private static final double SIDESTEP_LIFT = 0.12D;

    /**
     * {@return the dodge.left or dodge.right clip for the side it went} Sidesteps a melee or ranged hit, judged against
     * the yautja's own facing. The side with room wins; if both or neither are clear, the side it was already moving
     * toward.
     */
    public static com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip sidestep(Yautja yautja, Entity threat) {
        var away = yautja.position().subtract(threat.position());
        var flat = new Vec3(away.x, 0.0, away.z);
        var basis = flat.lengthSqr() < 1.0E-4 ? yautja.getLookAngle() : flat.normalize();
        var sideways = new Vec3(-basis.z, 0.0, basis.x).normalize();

        var thisWay = isClear(yautja, sideways);
        var thatWay = isClear(yautja, sideways.reverse());

        if (thisWay == thatWay) {
            var motion = yautja.getDeltaMovement();

            if (sideways.dot(new Vec3(motion.x, 0.0, motion.z)) < 0.0) {
                sideways = sideways.reverse();
            }
        } else if (!thisWay) {
            sideways = sideways.reverse();
        }

        yautja.setDeltaMovement(sideways.x * SIDESTEP_PUSH, SIDESTEP_LIFT, sideways.z * SIDESTEP_PUSH);
        yautja.hasImpulse = true;

        return sideOf(yautja, sideways);
    }

    /**
     * {@return dodge.right if {@code direction} is to the yautja's right, else dodge.left} Right of the facing is
     * (-look.z, look.x): facing north (0,-1) gives east (1,0).
     */
    public static com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip sideOf(Yautja yautja, Vec3 direction) {
        var yaw = Math.toRadians(yautja.getYRot());
        var lookX = -Math.sin(yaw);
        var lookZ = Math.cos(yaw);
        var rightDot = direction.x * -lookZ + direction.z * lookX;

        return rightDot >= 0.0
            ? com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip.RIGHT
            : com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip.LEFT;
    }

    private static boolean isClear(Yautja yautja, Vec3 direction) {
        var level = yautja.level();

        for (var step = 1; step <= 2; step++) {
            var probe = yautja.position().add(direction.scale(step));
            var feet = net.minecraft.core.BlockPos.containing(probe.x, probe.y + 0.1, probe.z);
            var head = net.minecraft.core.BlockPos.containing(probe.x, probe.y + yautja.getEyeHeight(), probe.z);

            if (
                !level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    || !level.getBlockState(head).getCollisionShape(level, head).isEmpty()
            ) {
                return false;
            }
        }

        return true;
    }

    /**
     * Throws the yautja clear, sideways to the threat rather than backwards, so it stays in melee range.
     */
    public static void roll(Yautja yautja, Entity threat) {
        var away = yautja.position().subtract(threat.position());
        var flat = new Vec3(away.x, 0.0, away.z);

        // Directly on top of it: any direction will do, so use the facing.
        var basis = flat.lengthSqr() < 1.0E-4 ? yautja.getLookAngle() : flat.normalize();
        var sideways = new Vec3(-basis.z, 0.0, basis.x);

        // Pick whichever side it is already leaning toward, so the roll reads as a continuation of its movement.
        var motion = yautja.getDeltaMovement();

        if (sideways.dot(new Vec3(motion.x, 0.0, motion.z)) < 0.0) {
            sideways = sideways.reverse();
        }

        yautja.setDeltaMovement(sideways.x * ROLL_DISTANCE * 0.25, ROLL_LIFT, sideways.z * ROLL_DISTANCE * 0.25);
        yautja.hasImpulse = true;
    }

    /**
     * {@return the nearby explosive or capture net worth rolling from, or null} It must be closing on the yautja; a
     * live explosive that has settled close by also counts.
     */
    public static Entity incomingThreat(Yautja yautja, double radius) {
        for (var entity : yautja.level().getEntities(yautja, yautja.getBoundingBox().inflate(radius))) {
            var explosive = isExplosive(entity);

            // A net counts too: rolling aside moves it out of the net's path, so the miss needs no special case.
            if (!explosive && !isNet(entity)) {
                continue;
            }

            var toYautja = yautja.position().subtract(entity.position());

            // Closing, or (explosives only) already close: a grenade at rest at its feet is still a threat, a net
            // that has stopped is not.
            var closing = entity.getDeltaMovement().dot(toYautja) > 0.0;

            if (closing || (explosive && toYautja.lengthSqr() <= SETTLED_EXPLOSIVE_RADIUS_SQR)) {
                return entity;
            }
        }

        return null;
    }

    /** {@return whether this is a capture net in flight} */
    private static boolean isNet(Entity entity) {
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());

        return "avp_predator".equals(key.getNamespace()) && "net".equals(key.getPath());
    }

    /**
     * {@return whether this entity is about to go off} Checked by registry key, since avp_human is optional. Vanilla
     * TNT and wind charges count too.
     */
    private static boolean isExplosive(Entity entity) {
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());

        if ("minecraft".equals(key.getNamespace())) {
            return "tnt".equals(key.getPath()) || "wind_charge".equals(key.getPath());
        }

        if (!"avp_human".equals(key.getNamespace())) {
            return false;
        }

        // rocket, grenade_thrown, nuke — anything whose whole purpose is to detonate.
        return "rocket".equals(key.getPath())
            || "grenade_thrown".equals(key.getPath())
            || "nuke".equals(key.getPath());
    }

    /** {@return the thing that should be rolled away from, or null} */
    public static Entity threatFrom(DamageSource source, LivingEntity fallback) {
        var direct = source.getDirectEntity();

        return direct != null ? direct : source.getEntity() != null ? source.getEntity() : fallback;
    }
}
