package com.predator.common.gameplay.entity.living.yautja;

import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * A player who strikes a yautja stays its prey for {@value #PROVOKED_TICKS} ticks after the last hit, unless they get
 * further than the grudge's escape distance away. Vanilla forgets the last attacker after 100 ticks, which let an
 * unarmed striker who backed off be dropped mid-chase.
 */
public final class YautjaProvocation {

    /** 60 seconds after the last hit. */
    public static final int PROVOKED_TICKS = 1200;

    /** Further than this and the provoker has escaped. */
    public static final double ESCAPE_DISTANCE = 64.0;

    /** Each grudge has its own escape distance: 64 for a strike, YautjaAimSense's range for being aimed at. */
    private record Grudge(
        UUID player,
        long until,
        double escapeDistance
    ) {}

    /** Server thread only; entries die with the yautja. */
    private static final Map<Yautja, Grudge> GRUDGES = new WeakHashMap<>();

    private YautjaProvocation() {}

    /** Records (or refreshes) a strike by a player. */
    public static void struckBy(Yautja yautja, Player player) {
        GRUDGES.put(yautja, new Grudge(player.getUUID(), yautja.level().getGameTime() + PROVOKED_TICKS, ESCAPE_DISTANCE));
    }

    /**
     * Records (or refreshes) a player who held a weapon on it long enough to be noticed (YautjaAimSense). Same 60 s as
     * a strike, with a longer escape distance so a distant sniper has not already "escaped".
     */
    public static void aimedAtBy(Yautja yautja, Player player, double escapeDistance) {
        GRUDGES.put(yautja, new Grudge(player.getUUID(), yautja.level().getGameTime() + PROVOKED_TICKS, escapeDistance));
    }

    /** Forgets this player's grudge, as when it loses them in mud (YautjaMudSense). */
    public static void forget(Yautja yautja, Player player) {
        var grudge = GRUDGES.get(yautja);

        if (grudge != null && grudge.player().equals(player.getUUID())) {
            GRUDGES.remove(yautja);
        }
    }

    /** {@return whether this player has a live grudge with the yautja and is still near enough to be hunted} */
    public static boolean isProvokedBy(Yautja yautja, Player player) {
        var grudge = GRUDGES.get(yautja);

        if (grudge == null || !grudge.player().equals(player.getUUID())) {
            return false;
        }

        if (
            yautja.level().getGameTime() > grudge.until()
                || yautja.distanceToSqr(player) > grudge.escapeDistance() * grudge.escapeDistance()
        ) {
            GRUDGES.remove(yautja);
            return false;
        }

        return true;
    }
}
