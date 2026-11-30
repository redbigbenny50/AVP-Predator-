package com.predator.common.gameplay.wright.skull;

/**
 * The three skull stand sizes. Each takes only its own group of skulls. Each size carries the height, in pixels, of the
 * stand's top where a skull sits.
 */
public enum TrophyStandSize {

    /** Runner, drone, warrior, prowler, spitter, carrier. (Boss heads never mount on a stand.) */
    SMALL("small", 9),

    /** Ravager, razor claw, praetorian, crusher, chrysalis, predalien; Warden, Elder Guardian and Wither trophies. */
    MEDIUM("medium", 11),

    /** Harbinger, queen, empress; Ravager Beast and Ender Dragon trophies. */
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
