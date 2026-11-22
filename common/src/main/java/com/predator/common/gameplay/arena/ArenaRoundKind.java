package com.predator.common.gameplay.arena;

/**
 * Nov 8 - the kinds of round, after MobArena's waves (his pick: special and champion rounds on top of the default).
 * <ul>
 * <li>DEFAULT - round + one per fighter, each mob drawn with equal chance from the pool (MobArena's "old" growth).</li>
 * <li>SPECIAL - every 4th round: ONE mob type from the pool, in a fixed big group (8 + 2 per fighter).</li>
 * <li>CHAMPION - every 10th round (it wins over a special round, as MobArena's single waves win over recurrent ones):
 * the pool's strongest mob, alone, with boss-level health ((fighters + 1) x 300, MobArena's "medium" boss health),
 * named and shown on the bar.</li>
 * </ul>
 */
public enum ArenaRoundKind {

    DEFAULT,
    SPECIAL,
    CHAMPION;

    public static ArenaRoundKind of(int round) {
        if (round % 10 == 0) {
            return CHAMPION;
        }

        return round % 4 == 0 ? SPECIAL : DEFAULT;
    }
}
