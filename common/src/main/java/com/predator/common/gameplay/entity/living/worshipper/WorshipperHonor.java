package com.predator.common.gameplay.entity.living.worshipper;

import com.predator.common.config.YautjaHonorConfig;
import com.predator.common.gameplay.hunt.HonorLedger;
import com.predator.common.gameplay.hunt.YautjaHonor;
import net.minecraft.server.level.ServerPlayer;

/**
 * Nov 8 - [stated] "leveling up a villager profession grants honor as do trades all be it slowly". Honor from the
 * worshippers goes into the same yautja ledger as advancement honor, so it counts toward being worthy of the hunt; both
 * rates are in {@code avp_predator-honor.json} ({@code worshippers} block), and 0 turns either off.
 */
public final class WorshipperHonor {

    private WorshipperHonor() {}

    /** One honor every {@code trades_per_honor} trades with any worshipper (default 16). */
    public static void onTrade(ServerPlayer player) {
        // Nov 29 - clan reputation for the trade, whatever the honor setting.
        com.predator.common.gameplay.clan.ClanRepEvents.onTrade(player);
        var every = YautjaHonorConfig.worshipperTradesPerHonor();
        if (every <= 0) {
            return;
        }
        var ledger = HonorLedger.get(player.server);
        if (ledger.countTrade(player.getUUID(), every, YautjaHonorConfig.unlockThreshold())) {
            YautjaHonor.awardWorthyIfDue(player);
        }
    }

    /**
     * A one-off payment when the player's trading levels a worshipper up: apprentice 1, journeyman 1, expert 2, master
     * 3.
     */
    public static void onLevelUp(ServerPlayer player, int newLevel) {
        var honor = YautjaHonorConfig.worshipperLevelHonor(newLevel);
        if (honor <= 0) {
            return;
        }
        HonorLedger.get(player.server).add(player.getUUID(), honor, YautjaHonorConfig.unlockThreshold());
        YautjaHonor.awardWorthyIfDue(player);
    }
}
