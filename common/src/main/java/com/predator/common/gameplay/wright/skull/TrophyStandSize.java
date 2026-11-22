package com.predator.common.gameplay.wright.skull;

/**
 * The three skull stand sizes. Each takes only its own group of skulls. Each size carries the height, in pixels, of the
 * stand's top where a skull sits.
 */
public enum TrophyStandSize {

    /** Runner, drone, warrior, prowler, spitter, carrier. */
    SMALL("small", 9),

    /** Ravager, razor claw, praetorian, crusher, chrysalis, predalien. */
    MEDIUM("medium", 11),

    /** Harbinger, queen, empress. */
    LARGE("large", 14);

    private final String id;

    private final int seat;

    TrophyStandSize(String id, int seat) {
        this.id = id;
        this.seat = seat;
    }

    public String id() {
        return id;
    }

    public int seat() {
        return seat;
    }
}
