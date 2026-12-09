package com.predator.common.gameplay.entity.living.yautja.util;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The yautja side of the alien truce. A yautja within {@value #CONTACT_RADIUS} blocks of a live xenomorph (or of a
 * marine fighting one) is in contact; until {@value #TRUCE_SECONDS} seconds after the last contact, avp_human marines
 * are not valid targets ({@link YautjaPredicates#isValidTarget}). A Hunter keeps its player. avp_human mirrors this, so
 * neither mod needs the other. At most one box query per yautja per second; weak keys; server thread only.
 */
public final class YautjaAlienTruce {

    /** How close a xenomorph has to be to count as contact, in blocks. */
    public static final double CONTACT_RADIUS = 24.0;

    /** How long the truce lasts after the last contact, in seconds. */
    public static final int TRUCE_SECONDS = 90;

    private static final int TRUCE_TICKS = TRUCE_SECONDS * 20;

    private static final int RECHECK_TICKS = 20;

    /** Per yautja: [last check game time, truce until game time]. */
    private static final Map<Yautja, long[]> STATE = new WeakHashMap<>();

    private YautjaAlienTruce() {
        throw new UnsupportedOperationException();
    }

    /**
     * {@return whether the truce spares {@code other} from this yautja} True for a marine while the truce holds, unless
     * that marine is itself targeting a yautja (each side measures contact from where it stands).
     *
     * @param yautja the yautja
     * @param other  the candidate
     */
    public static boolean spares(Yautja yautja, Entity other) {
        if (!isMarine(other) || !isActive(yautja)) {
            return false;
        }

        return !(other instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() instanceof Yautja);
    }

    /**
     * {@return whether this yautja is honouring the truce right now}
     *
     * @param yautja the yautja
     */
    public static boolean isActive(Yautja yautja) {
        if (yautja.level().isClientSide) {
            return false;
        }

        var now = yautja.level().getGameTime();
        var state = STATE.computeIfAbsent(yautja, $ -> new long[] { Long.MIN_VALUE / 2, 0L });

        if (now - state[0] >= RECHECK_TICKS || now < state[0]) {
            state[0] = now;

            if (hasContact(yautja)) {
                state[1] = now + TRUCE_TICKS;
            }
        }

        return now < state[1];
    }

    private static boolean hasContact(Yautja yautja) {
        var target = yautja.getTarget();

        if (target != null && isXeno(target)) {
            return true;
        }

        return !yautja.level()
            .getEntitiesOfClass(LivingEntity.class, yautja.getBoundingBox().inflate(CONTACT_RADIUS), YautjaAlienTruce::isContact)
            .isEmpty();
    }

    /**
     * Contact is a xenomorph nearby, or a nearby marine that is fighting one. The same xenos count on both sides, so a
     * yautja a little further out still honours the truce the marine is keeping.
     */
    private static boolean isContact(LivingEntity entity) {
        return isXeno(entity)
            || (isMarine(entity)
                && entity instanceof net.minecraft.world.entity.Mob mob
                && mob.getTarget() != null
                && isXeno(mob.getTarget()));
    }

    /**
     * {@return whether {@code entity} is on the marines' side of the truce} By registry id, so avp_human need not be
     * installed: the USCM soldiers and the marine dog count, the Weyland-Yutani units (wy_*) do not. Mirrors
     * avp_human's MarineAlienTruce.
     *
     * @param entity the entity
     */
    public static boolean isMarine(Entity entity) {
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());

        if (!"avp_human".equals(key.getNamespace())) {
            return false;
        }

        var path = key.getPath();

        return "marine".equals(path) || "tactical_marine".equals(path) || "marine_dog".equals(path);
    }

    /**
     * A live xenomorph that counts as contact: any avp_alien mob but an egg, and not one held captive with its AI off.
     */
    private static boolean isXeno(LivingEntity entity) {
        if (!entity.isAlive() || (entity instanceof net.minecraft.world.entity.Mob mob && mob.isNoAi())) {
            return false;
        }

        var key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());

        return "avp_alien".equals(key.getNamespace()) && !key.getPath().contains("ovomorph");
    }
}
