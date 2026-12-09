package com.predator.common.gameplay.arena;

/**
 * Kinds of round, after MobArena's waves.
 * <ul>
 * <li>DEFAULT - round + one per fighter, each mob drawn with equal chance from the pool.</li>
 * <li>SPECIAL - every 4th round: one mob type from the pool in a big group (8 + 2 per fighter).</li>
 * <li>CHAMPION - every 10th round (beats SPECIAL): the pool's strongest mob alone, (fighters + 1) x 300 health,
 * named.</li>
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
