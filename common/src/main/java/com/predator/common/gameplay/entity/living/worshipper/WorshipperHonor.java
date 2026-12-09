package com.predator.common.gameplay.entity.living.worshipper;

import com.predator.common.config.YautjaHonorConfig;
import com.predator.common.gameplay.hunt.HonorLedger;
import com.predator.common.gameplay.hunt.YautjaHonor;
import net.minecraft.server.level.ServerPlayer;

/**
 * Honor from worshippers: trading and levelling them up pay into the same yautja ledger as advancement honor. Both
 * rates are in {@code avp_predator-honor.json} ({@code worshippers} block); 0 turns either off.
 */
public final class WorshipperHonor {

    private WorshipperHonor() {}

    /** One honor every {@code trades_per_honor} trades with any worshipper (default 16). */
    public static void onTrade(ServerPlayer player) {
        // Clan reputation for the trade, whatever the honor setting.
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
     * A one-off payment when the player's trading levels a worshipper up; the amount per level comes from the config.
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
