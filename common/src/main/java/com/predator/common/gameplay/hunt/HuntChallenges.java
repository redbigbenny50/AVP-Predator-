package com.predator.common.gameplay.hunt;

import com.predator.common.gameplay.clan.ClanRank;
import com.predator.common.gameplay.clan.ClanReputation;
import com.predator.common.gameplay.clan.YautjaClan;
import com.predator.common.gameplay.entity.living.yautja.YautjaClass;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Choosing your own hunts, unlocked for good at {@link #UNLOCK_HONOR} honor and {@link #UNLOCK_WINS} hunt wins; then
 * the full-moon hunts can be toggled. A challenge calls a Hunter of a tier the player's Jungle Clan rank allows, or any
 * champion. Tier challenges stake 100 honor per rung and pay 1.75x; champions stake 200 per rung and pay 2.2x, with the
 * kill honor on top. Waits are 3 days (tier) and 8 (champion). The Hunter comes that night, straight to the attack.
 */
public final class HuntChallenges {

    public static final int UNLOCK_HONOR = 2500;

    public static final int UNLOCK_WINS = 5;

    public static final int TIER_WAIT_DAYS = 3;

    public static final int CHAMPION_WAIT_DAYS = 8;

    public static final float TIER_PAYOUT = 1.75F;

    public static final float CHAMPION_PAYOUT = 2.2F;

    public static final int CHAMPION_WIN_REP = 1000;

    public static final int TIER_LOSS_REP = -50;

    public static final int CHAMPION_LOSS_REP = -100;

    /** The challenges in hub order: the five Hunter tiers, then the champions (index 5 on). */
    public static final List<YautjaClass> CHOICES = List.of(
        YautjaClass.YOUNGBLOOD,
        YautjaClass.BLOODED,
        YautjaClass.ELITE,
        YautjaClass.ELDER,
        YautjaClass.CLAN_LEADER,
        YautjaClass.WOLF
    );

    public static final int FIRST_CHAMPION = 5;

    private HuntChallenges() {}

    public static boolean isChampion(int choice) {
        return choice >= FIRST_CHAMPION;
    }

    /** {@return the honor this challenge stakes} */
    public static int cost(int choice) {
        var rung = HunterLadder.rungOf(CHOICES.get(choice).tier());
        return isChampion(choice) ? 200 * (rung + 1) : 100 * (rung + 1);
    }

    /** {@return the honor a win pays back (before the kill honor)} */
    public static int payout(int choice) {
        return Math.round(cost(choice) * (isChampion(choice) ? CHAMPION_PAYOUT : TIER_PAYOUT));
    }

    /** {@return the highest Hunter rung this rank may challenge, -1 for none} */
    public static int maxRung(ClanRank rank) {
        return switch (rank) {
            case WAR_ENEMY, BLOOD_FEUD -> -1;
            case DISHONORED, PREY -> 0;
            case MARKED, WORTHY -> 1;
            case HONORED, PROVEN -> 2;
            case HUNT_KIN -> 3;
            case BLOOD_KIN -> 4;
        };
    }

    /** {@return whether this rank may challenge this choice} */
    public static boolean rankAllows(ClanRank rank, int choice) {
        if (rank.hostile()) {
            return false;
        }

        return isChampion(choice) || HunterLadder.rungOf(CHOICES.get(choice).tier()) <= maxRung(rank);
    }

    /** {@return days still to wait for this kind of challenge, 0 if none} */
    public static int waitDays(HuntLedger.Entry entry, boolean champion, long today) {
        var last = champion ? entry.lastChampionChallengeDay : entry.lastTierChallengeDay;
        var wait = champion ? CHAMPION_WAIT_DAYS : TIER_WAIT_DAYS;

        // The last challenge is stored as a day number, and setting the clock (/time set) moves the day backwards. A
        // challenge "in the future" counts as made today, so the wait never exceeds its length.
        if (last > today) {
            return wait;
        }

        return (int) Math.max(0L, last + wait - today);
    }

    /**
     * Moves a challenge day the clock has fallen behind back to today, so the wait counts down from now.
     * {@return whether anything changed}
     */
    private static boolean settleClock(HuntLedger.Entry entry, long today) {
        var changed = false;

        if (entry.lastTierChallengeDay > today) {
            entry.lastTierChallengeDay = today;
            changed = true;
        }

        if (entry.lastChampionChallengeDay > today) {
            entry.lastChampionChallengeDay = today;
            changed = true;
        }

        return changed;
    }

    /**
     * The overworld's day number, the clock bounties, offerings and clan limits use. Not the player's dimension, which
     * may keep its own time.
     */
    public static long today(ServerPlayer player) {
        return today(player.server);
    }

    /**
     * The overworld's day number. With the daylight cycle off the time of day never moves, so the days are counted on
     * the world's running clock instead and the daily limits still reset.
     */
    public static long today(net.minecraft.server.MinecraftServer server) {
        var overworld = server.overworld();
        var time = overworld.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DAYLIGHT)
            ? overworld.getDayTime()
            : overworld.getGameTime();
        return time / 24000L;
    }

    /** Marks the challenges unlocked once the player has reached them. {@return whether they are} */
    public static boolean checkUnlock(ServerPlayer player, HuntLedger ledger, HuntLedger.Entry entry) {
        if (!entry.challengesUnlocked) {
            var honor = HonorLedger.get(player.server).entry(player.getUUID()).honor();

            if (honor >= UNLOCK_HONOR && entry.huntsWon >= UNLOCK_WINS) {
                entry.challengesUnlocked = true;
                ledger.touch();
            }
        }

        return entry.challengesUnlocked;
    }

    /** Turns the full-moon hunts off (once unlocked) or back on (always). */
    public static void toggleAuto(ServerPlayer player) {
        var ledger = HuntLedger.get(player.server);
        var entry = ledger.entry(player.getUUID());

        if (entry.autoHunt && !checkUnlock(player, ledger, entry)) {
            return;
        }

        entry.autoHunt = !entry.autoHunt;
        ledger.touch();
        say(
            player,
            entry.autoHunt
                ? "The hunters moon will call a hunter for you again."
                : "No hunter will come on the full moon. Issue a challenge to call one.",
            ChatFormatting.DARK_RED
        );
    }

    /** Issues a challenge, every check made here on the server. */
    public static void issue(ServerPlayer player, int choice) {
        if (choice < 0 || choice >= CHOICES.size()) {
            return;
        }

        var ledger = HuntLedger.get(player.server);
        var entry = ledger.entry(player.getUUID());
        var champion = isChampion(choice);
        var today = today(player);

        if (settleClock(entry, today)) {
            ledger.setDirty();
        }
        var honorLedger = HonorLedger.get(player.server);
        var honor = honorLedger.entry(player.getUUID()).honor();
        var rank = ClanReputation.rank(player, YautjaClan.JUNGLE);
        var cost = cost(choice);
        String refusal = null;

        if (!checkUnlock(player, ledger, entry)) {
            refusal = "Challenges open at 2,500 honor and 5 hunts won.";
        } else if (entry.exempt) {
            refusal = "You are exempt from the hunt.";
        } else if (entry.stage != HuntLedger.Stage.NONE) {
            refusal = "A hunt is already under way.";
        } else if (!rankAllows(rank, choice)) {
            refusal = rank.hostile() ? "The Jungle Clan does not accept your challenge." : "Your clan rank is too low for that challenge.";
        } else if (waitDays(entry, champion, today) > 0) {
            refusal = "You must wait " + waitDays(entry, champion, today) + " more days.";
        } else if (honor < cost) {
            refusal = "You need " + cost + " honor to stake on that challenge.";
        }

        if (refusal != null) {
            say(player, refusal, ChatFormatting.GRAY);
            return;
        }

        // Paid now, not on the win: a lost challenge loses the stake. (The last argument only marks a player worthy; it
        // is not a floor.)
        honorLedger.setHonor(player.getUUID(), honor - cost, com.predator.common.config.YautjaHonorConfig.unlockThreshold());
        var called = CHOICES.get(choice);
        entry.challengeClass = called.serializedName();
        entry.challengeStake = cost;
        entry.challengeChampion = champion;

        if (champion) {
            entry.lastChampionChallengeDay = today;
        } else {
            entry.lastTierChallengeDay = today;
        }

        entry.hunterTier = called.tier().serializedName();
        entry.nextSendTick = 0L;
        ledger.countChallengeIssued(entry);
        ledger.setStage(entry, HuntLedger.Stage.AWAITING_ATTACK);
        say(player, "Your challenge is accepted. " + name(called) + " will come for you when night falls.", ChatFormatting.DARK_RED);
    }

    /** A challenge Hunter died at the player's own hand: the stake comes back multiplied. */
    static void onWon(ServerPlayer player, HuntLedger.Entry entry) {
        var choice = CHOICES.indexOf(YautjaClass.byName(entry.challengeClass));

        if (choice < 0) {
            return;
        }

        var honorLedger = HonorLedger.get(player.server);
        var pay = payout(choice);
        var honor = honorLedger.entry(player.getUUID()).honor() + pay;
        honorLedger.setHonor(player.getUUID(), honor, com.predator.common.config.YautjaHonorConfig.unlockThreshold());
        YautjaHonor.awardWorthyIfDue(player);
        say(player, "Challenge won. Your stake returns as " + pay + " honor.", ChatFormatting.GOLD);
        HuntLedger.get(player.server).countChallengeWon(entry);

        if (entry.challengeChampion) {
            ClanReputation.spread(player, YautjaClan.JUNGLE, CHAMPION_WIN_REP, "champion defeated");
        } else {
            com.predator.common.gameplay.clan.ClanRepEvents.onHuntWon(player, HunterLadder.rungOf(CHOICES.get(choice).tier()));
        }
    }

    /**
     * The challenge ended with no winner: its Hunter died to something else, or hunts were switched off or the player
     * exempted. The stake goes back, with a word if they are online. Call before the hunt is ended (that clears it).
     */
    static void refundUnfinished(net.minecraft.server.MinecraftServer server, java.util.UUID playerId, HuntLedger.Entry entry, String why) {
        var stake = entry.challengeStake;

        if (stake <= 0) {
            return;
        }

        var honorLedger = HonorLedger.get(server);
        honorLedger.setHonor(
            playerId,
            honorLedger.entry(playerId).honor() + stake,
            com.predator.common.config.YautjaHonorConfig.unlockThreshold()
        );
        entry.challengeStake = 0;

        var player = server.getPlayerList().getPlayer(playerId);

        if (player != null) {
            YautjaHonor.awardWorthyIfDue(player);
            say(player, why + " Your stake of " + stake + " honor is returned.", ChatFormatting.GRAY);
        }
    }

    /** The challenged Hunter killed the player: the stake is lost (already paid) and rep falls. */
    static void onLost(ServerPlayer player, HuntLedger.Entry entry) {
        say(player, "Challenge lost. Your stake of " + entry.challengeStake + " honor is gone.", ChatFormatting.DARK_RED);
        ClanReputation.change(player, YautjaClan.JUNGLE, entry.challengeChampion ? CHAMPION_LOSS_REP : TIER_LOSS_REP, "challenge lost");
    }

    /** {@return a display name, e.g. "A Clan Leader" or "Wolf"} */
    public static String name(YautjaClass called) {
        return switch (called) {
            case WOLF -> "Wolf";
            case YOUNGBLOOD -> "A Youngblood";
            case BLOODED -> "A Blooded hunter";
            case ELITE -> "An Elite";
            case ELDER -> "An Elder";
            case CLAN_LEADER -> "A Clan Leader";
            default -> "A hunter";
        };
    }

    private static void say(ServerPlayer player, String text, ChatFormatting colour) {
        player.sendSystemMessage(Component.literal(text).withStyle(colour, ChatFormatting.ITALIC));
    }

    // ------------------------------------------------------------------------------------------------ admin

    /** Admin: unlock (or lock again) choosing your own hunts, whatever the player's honor and wins. */
    public static void setUnlocked(ServerPlayer player, boolean unlocked) {
        var ledger = HuntLedger.get(player.server);
        ledger.entry(player.getUUID()).challengesUnlocked = unlocked;
        ledger.touch();
    }

    /** Admin: clears the challenge waits. */
    public static void clearWaits(ServerPlayer player) {
        var ledger = HuntLedger.get(player.server);
        var entry = ledger.entry(player.getUUID());
        entry.lastTierChallengeDay = -1000L;
        entry.lastChampionChallengeDay = -1000L;
        ledger.touch();
    }

    /** Admin: the full-moon hunts on or off, without the unlock. */
    public static void setAuto(ServerPlayer player, boolean on) {
        var ledger = HuntLedger.get(player.server);
        ledger.entry(player.getUUID()).autoHunt = on;
        ledger.touch();
    }

    /**
     * Admin: ends the challenge under way (its Hunter leaves). With {@code refund} the stake goes back. {@return the
     * stake, or -1 if there was none}
     */
    public static int cancel(ServerPlayer player, boolean refund) {
        var ledger = HuntLedger.get(player.server);
        var entry = ledger.entry(player.getUUID());

        if (entry.challengeClass.isEmpty()) {
            return -1;
        }

        var stake = entry.challengeStake;

        if (refund && stake > 0) {
            var honorLedger = HonorLedger.get(player.server);
            honorLedger.setHonor(
                player.getUUID(),
                honorLedger.entry(player.getUUID()).honor() + stake,
                com.predator.common.config.YautjaHonorConfig.unlockThreshold()
            );
            YautjaHonor.awardWorthyIfDue(player);
        }

        // Through the normal withdraw, so the Hunter (and any squad) leaves and the ledger ends cleanly.
        HuntDirector.withdraw(player.server.overworld(), ledger, entry, HuntLedger.Stage.NONE);
        ledger.endHunt(entry);
        return stake;
    }

    /** {@return "moon hunts on, challenge none" style text for the hunt status command} */
    public static String statusText(ServerPlayer player) {
        var state = hubState(player);
        return "moon hunts " + (state.autoHunt() ? "on" : "off") + ", challenges " + (state.unlocked() ? "unlocked" : "locked")
            + ", challenge " + (state.challenge().isEmpty() ? "none" : state.challenge());
    }

    /** What the faction hub shows of the player's hunts. */
    public record HubState(
        boolean autoHunt,
        boolean unlocked,
        boolean busy,
        String challenge,
        int tierWait,
        int championWait
    ) {}

    public static HubState hubState(ServerPlayer player) {
        var ledger = HuntLedger.get(player.server);
        var entry = ledger.entry(player.getUUID());
        var today = today(player);

        if (settleClock(entry, today)) {
            ledger.setDirty();
        }

        return new HubState(
            entry.autoHunt,
            checkUnlock(player, ledger, entry),
            entry.stage != HuntLedger.Stage.NONE,
            entry.challengeClass,
            waitDays(entry, false, today),
            waitDays(entry, true, today)
        );
    }
}
