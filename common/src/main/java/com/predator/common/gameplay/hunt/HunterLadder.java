package com.predator.common.gameplay.hunt;

import com.predator.common.gameplay.entity.living.yautja.YautjaTier;
import net.minecraft.util.RandomSource;

/**
 * Which tier of Hunter comes for a player. Nov 29 - [stated] "since we have a rep system i say that will control what
 * hunts you": the old honor ladder (Oct 4) is gone, and the tier follows the player's Jungle Clan rank
 * ({@link #rollByRank}). The rungs are still used to price challenges and to pay kill honor and rep by tier.
 */
public final class HunterLadder {

    /** Rung to tier. Unblooded is never a Hunter. */
    private static final YautjaTier[] RUNGS = {
        YautjaTier.YOUNGBLOOD,
        YautjaTier.BLOODED,
        YautjaTier.ELITE,
        YautjaTier.ELDER,
        YautjaTier.CLAN_LEADER
    };

    private HunterLadder() {}

    /** {@return the rung of a tier, or 0 for anything not on it} */
    public static int rungOf(YautjaTier tier) {
        for (var rung = 0; rung < RUNGS.length; rung++) {
            if (RUNGS[rung] == tier) {
                return rung;
            }
        }

        return 0;
    }

    /**
     * Nov 29 - [stated] the Hunter's tier follows the player's Jungle Clan rank: Dishonored and Prey a Youngblood;
     * Marked half Youngblood, half Blooded; Worthy Blooded; Honored half Blooded, half Elite; Proven Elite; Hunt Kin
     * half Elite, half Elder; Blood Kin half Elder, half Clan Leader. A Blood Feud sends a Blooded (with a second as
     * its squad), a War Enemy an Elder (with two Blooded).
     */
    static YautjaTier rollByRank(com.predator.common.gameplay.clan.ClanRank rank, RandomSource random) {
        var coin = random.nextBoolean();

        return switch (rank) {
            case WAR_ENEMY -> YautjaTier.ELDER;
            case BLOOD_FEUD, WORTHY -> YautjaTier.BLOODED;
            case DISHONORED, PREY -> YautjaTier.YOUNGBLOOD;
            case MARKED -> coin ? YautjaTier.YOUNGBLOOD : YautjaTier.BLOODED;
            case HONORED -> coin ? YautjaTier.BLOODED : YautjaTier.ELITE;
            case PROVEN -> YautjaTier.ELITE;
            case HUNT_KIN -> coin ? YautjaTier.ELITE : YautjaTier.ELDER;
            case BLOOD_KIN -> coin ? YautjaTier.ELDER : YautjaTier.CLAN_LEADER;
        };
    }

    /** {@return how many yautja come with the Hunter} — [stated] a Blood Feud is two yautja, a War Enemy three. */
    static int squadSize(com.predator.common.gameplay.clan.ClanRank rank) {
        return switch (rank) {
            case WAR_ENEMY -> 2;
            case BLOOD_FEUD -> 1;
            default -> 0;
        };
    }
}
