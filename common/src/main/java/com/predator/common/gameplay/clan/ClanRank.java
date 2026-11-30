package com.predator.common.gameplay.clan;

/**
 * Nov 29 - a player's rank with a clan, from their reputation with it (the team doc's Ranks table). [stated] the ranks
 * carry player names, not the yautja ones: "Prey, Marked, Worthy, Honored, Proven, Hunt Kin, Blood Kin", and below Prey
 * "blood fued" and "war enemy". Each rank starts at its value and runs to the next.
 * <p>
 * Nov 29 - [stated] "make a buffer rep called dishonored -1 to -999": one bad act no longer sends a death squad.
 * Dishonored is a warning step and is treated like Prey (Youngblood Hunters, tier 1 bounties, no buying). Blood Feud is
 * now -1,000 to -2,000, War Enemy below -2,000.
 */
public enum ClanRank {

    WAR_ENEMY("WAR ENEMY", "War Enemy", Integer.MIN_VALUE),
    BLOOD_FEUD("BLOOD FEUD", "Blood Feud", -2000),
    DISHONORED("DISHONORED", "Dishonored", -999),
    PREY("PREY", "Prey", 0),
    MARKED("MARKED", "Marked", 1000),
    WORTHY("WORTHY", "Worthy", 2000),
    HONORED("HONORED", "Honored", 3000),
    PROVEN("PROVEN", "Proven", 4500),
    HUNT_KIN("HUNT KIN", "Hunt Kin", 6000),
    BLOOD_KIN("BLOOD KIN", "Blood Kin", 8000);

    private final String label;

    private final String displayName;

    private final int startsAt;

    ClanRank(String label, String displayName, int startsAt) {
        this.label = label;
        this.displayName = displayName;
        this.startsAt = startsAt;
    }

    /** {@return the upper-case name the faction hub shows} */
    public String label() {
        return label;
    }

    public String displayName() {
        return displayName;
    }

    public int startsAt() {
        return startsAt;
    }

    /** {@return whether the clan treats this player as an enemy (shop closed, squads sent)} */
    public boolean hostile() {
        return this == WAR_ENEMY || this == BLOOD_FEUD;
    }

    /** {@return the rank above this one, or null at the top} */
    public ClanRank next() {
        var ranks = values();
        return ordinal() + 1 < ranks.length ? ranks[ordinal() + 1] : null;
    }

    public static ClanRank of(int points) {
        var ranks = values();

        for (var i = ranks.length - 1; i > 0; i--) {
            if (points >= ranks[i].startsAt) {
                return ranks[i];
            }
        }

        return WAR_ENEMY;
    }
}
