package com.predator.common.gameplay.clan;

import com.predator.common.registry.init.PredatorGameRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Every player's reputation with each yautja clan, saved with the world on the overworld's storage like the honor
 * ledger. Some small capped gains apply to every clan ({@link #all}); fighting a clan's yautja gives that clan the full
 * amount and every other a tenth ({@link #spread}). Daily limits reset with the overworld's day, per player. Changes
 * are announced in chat unless the {@code repnotice} game rule is off.
 */
public final class ClanReputation extends SavedData {

    private static final String FILE_ID = "avp_predator_reputation";

    private final Map<UUID, Entry> entries = new HashMap<>();

    /** One player's reputation with every clan, and what they have used of today's limits. */
    public static final class Entry {

        private final Map<YautjaClan, Integer> points = new EnumMap<>(YautjaClan.class);

        private long day = -1;

        /** Today's capped gains, by limit name. */
        private final Map<String, Integer> today = new HashMap<>();

        public int points(YautjaClan clan) {
            return points.getOrDefault(clan, 0);
        }

        public ClanRank rank(YautjaClan clan) {
            return ClanRank.of(points(clan));
        }
    }

    public static ClanReputation get(MinecraftServer server) {
        return server.overworld()
            .getDataStorage()
            .computeIfAbsent(
                new SavedData.Factory<>(ClanReputation::new, ClanReputation::load, null),
                FILE_ID
            );
    }

    public Entry entry(UUID player) {
        return entries.computeIfAbsent(player, ignored -> new Entry());
    }

    // ------------------------------------------------------------------------------------------------ reading

    public static int points(ServerPlayer player, YautjaClan clan) {
        return get(player.server).entry(player.getUUID()).points(clan);
    }

    public static ClanRank rank(ServerPlayer player, YautjaClan clan) {
        return ClanRank.of(points(player, clan));
    }

    // ------------------------------------------------------------------------------------------------ changing

    /** Changes one clan's reputation, no limit. {@return the change made} */
    public static int change(ServerPlayer player, YautjaClan clan, int amount, String reason) {
        if (amount == 0) {
            return 0;
        }

        var ledger = get(player.server);
        ledger.apply(player, clan, amount, reason);
        return amount;
    }

    /**
     * A gain under a daily limit: {@code limit} reputation a day under the name {@code limitName} (counted per clan).
     * {@return what was actually given}
     */
    public static int capped(ServerPlayer player, YautjaClan clan, int amount, String limitName, int limit, String reason) {
        var ledger = get(player.server);
        var given = ledger.allow(player, limitName + ":" + clan.id(), amount, limit);
        ledger.apply(player, clan, given, reason);
        return given;
    }

    /**
     * The same change with every clan, counted once against a daily limit (0 for none). {@return what each clan was
     * given}
     */
    public static int all(ServerPlayer player, int amount, String limitName, int limit, String reason) {
        var ledger = get(player.server);
        var given = limit > 0 ? ledger.allow(player, limitName + ":all", amount, limit) : amount;

        if (given == 0) {
            return 0;
        }

        var entry = ledger.entry(player.getUUID());

        for (var clan : YautjaClan.values()) {
            ledger.applyQuiet(player, entry, clan, given);
        }

        ledger.setDirty();
        notice(player, given, " reputation with every clan" + why(reason));
        return given;
    }

    /** The clan involved gets the full amount, every other clan one tenth. */
    public static void spread(ServerPlayer player, YautjaClan clan, int amount, String reason) {
        var ledger = get(player.server);
        ledger.apply(player, clan, amount, reason);
        var tenth = rounded(amount / 10.0D);

        if (tenth == 0) {
            return;
        }

        var entry = ledger.entry(player.getUUID());

        for (var other : YautjaClan.values()) {
            if (other != clan) {
                ledger.applyQuiet(player, entry, other, tenth);
            }
        }

        ledger.setDirty();
        notice(player, tenth, " reputation with every other clan");
    }

    /** {@return how many times today {@code limitName} has been used} (for count limits such as altar offerings) */
    public static int usedToday(ServerPlayer player, String limitName) {
        var ledger = get(player.server);
        var entry = ledger.fresh(player);
        return entry.today.getOrDefault(limitName, 0);
    }

    public static void useToday(ServerPlayer player, String limitName, int amount) {
        var ledger = get(player.server);
        var entry = ledger.fresh(player);
        entry.today.merge(limitName, amount, Integer::sum);
        ledger.setDirty();
    }

    /** Admin: every clan back to 0 and today's limits cleared. */
    public static void resetAll(ServerPlayer player) {
        var ledger = get(player.server);
        var entry = ledger.entry(player.getUUID());
        entry.points.clear();
        entry.today.clear();
        ledger.setDirty();
    }

    /** Admin: today's limits (trophy sales, altar offerings, trades, defending, worthy kills) start again. */
    public static void clearToday(ServerPlayer player) {
        var ledger = get(player.server);
        ledger.fresh(player).today.clear();
        ledger.setDirty();
    }

    /** Admin: what has been used of today's limits, by limit name. */
    public static java.util.Map<String, Integer> today(ServerPlayer player) {
        return new java.util.TreeMap<>(get(player.server).fresh(player).today);
    }

    /** Debug and admin: sets a clan's reputation outright. */
    public static void set(ServerPlayer player, YautjaClan clan, int points) {
        var ledger = get(player.server);
        var entry = ledger.entry(player.getUUID());
        var before = entry.rank(clan);
        entry.points.put(clan, points);
        ledger.setDirty();
        announceRank(player, clan, before, entry.rank(clan));
    }

    private int allow(ServerPlayer player, String key, int amount, int limit) {
        if (amount <= 0 || limit <= 0) {
            return amount;
        }

        var entry = fresh(player);
        var used = entry.today.getOrDefault(key, 0);
        var given = Math.max(0, Math.min(amount, limit - used));

        if (given > 0) {
            entry.today.put(key, used + given);
            setDirty();
        }

        return given;
    }

    /** {@return the player's entry with today's limits cleared if the day has turned} */
    private Entry fresh(ServerPlayer player) {
        var entry = entry(player.getUUID());
        var day = com.predator.common.gameplay.hunt.HuntChallenges.today(player);

        if (entry.day != day) {
            entry.day = day;
            entry.today.clear();
            setDirty();
        }

        return entry;
    }

    private void apply(ServerPlayer player, YautjaClan clan, int amount, String reason) {
        if (amount == 0) {
            return;
        }

        var entry = entry(player.getUUID());
        applyQuiet(player, entry, clan, amount);
        setDirty();
        notice(player, amount, " reputation with the " + clan.displayName() + why(reason));
    }

    private void applyQuiet(ServerPlayer player, Entry entry, YautjaClan clan, int amount) {
        var before = entry.rank(clan);
        entry.points.merge(clan, amount, Integer::sum);
        var line = rankLine(clan, before, entry.rank(clan));

        // Every caller also queues the amount (notice), so the rank change waits with it and is shown after it.
        if (line != null) {
            var waiting = WAITING.computeIfAbsent(player.getUUID(), ignored -> new Waiting());

            if (waiting.lines.isEmpty() && waiting.ranks.isEmpty()) {
                waiting.dueTick = player.server.getTickCount() + NOTICE_GATHER_TICKS;
            }

            waiting.ranks.add(line);
        }
    }

    /** Said at once (an admin setting reputation outright, with no amount line to follow). */
    private static void announceRank(ServerPlayer player, YautjaClan clan, ClanRank before, ClanRank after) {
        var line = rankLine(clan, before, after);

        if (line != null && player.serverLevel().getGameRules().getBoolean(PredatorGameRules.REP_NOTICE)) {
            player.sendSystemMessage(line);
        }
    }

    /** {@return the line for a change of rank} or null when the rank did not change. Always a line of its own. */
    private static @org.jetbrains.annotations.Nullable Component rankLine(YautjaClan clan, ClanRank before, ClanRank after) {
        if (before == after) {
            return null;
        }

        var up = after.ordinal() > before.ordinal();
        return Component.literal("The " + clan.displayName() + " now sees you as " + after.displayName() + ".")
            .withStyle(up ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    /**
     * The one way a fractional reputation amount becomes whole: floor, so gains round down and penalties round up (2.5
     * gives 2, -2.5 costs 3). Every share or tenth of reputation goes through here.
     */
    public static int rounded(double amount) {
        return (int) Math.floor(amount);
    }

    /** How long changes of the same kind are gathered before their one line is shown: half a second. */
    private static final int NOTICE_GATHER_TICKS = 10;

    /** One player's changes waiting to be shown: the wording after the number, with the total and how many it is. */
    private static final class Waiting {

        private final java.util.Map<String, int[]> lines = new java.util.LinkedHashMap<>();

        /** Changes of rank the gathered amounts caused, shown after them. */
        private final java.util.List<Component> ranks = new java.util.ArrayList<>();

        private int dueTick;
    }

    /** Server thread only. Emptied as lines are shown, and for a player who has left. */
    private static final Map<UUID, Waiting> WAITING = new HashMap<>();

    /**
     * Queues a chat line: changes with the same wording within half a second are summed into one line with a count
     * ("-12 reputation with every clan (killed a colonist) x4"). The reputation has already changed; only the message
     * waits.
     */
    private static void notice(ServerPlayer player, int amount, String wording) {
        var waiting = WAITING.computeIfAbsent(player.getUUID(), ignored -> new Waiting());

        if (waiting.lines.isEmpty() && waiting.ranks.isEmpty()) {
            waiting.dueTick = player.server.getTickCount() + NOTICE_GATHER_TICKS;
        }

        var line = waiting.lines.computeIfAbsent(wording, ignored -> new int[2]);
        line[0] += amount;
        line[1]++;
    }

    /** Once a tick (the overworld's): shows the lines that have waited long enough. */
    public static void tickLevel(net.minecraft.world.level.Level level) {
        if (
            WAITING.isEmpty() || !(level instanceof net.minecraft.server.level.ServerLevel serverLevel)
                || serverLevel.dimension() != net.minecraft.world.level.Level.OVERWORLD
        ) {
            return;
        }

        var server = serverLevel.getServer();
        var now = server.getTickCount();

        for (var iterator = WAITING.entrySet().iterator(); iterator.hasNext();) {
            var entry = iterator.next();
            var waiting = entry.getValue();

            // Still gathering. A due time far ahead is left from another world with a higher tick count: show it now.
            if (now < waiting.dueTick && waiting.dueTick - now <= NOTICE_GATHER_TICKS) {
                continue;
            }

            iterator.remove();
            var player = server.getPlayerList().getPlayer(entry.getKey());

            if (player == null || !player.serverLevel().getGameRules().getBoolean(PredatorGameRules.REP_NOTICE)) {
                continue;
            }

            for (var line : waiting.lines.entrySet()) {
                var total = line.getValue()[0];
                var count = line.getValue()[1];

                if (total == 0) {
                    continue;
                }

                player.sendSystemMessage(
                    Component.literal(signed(total) + line.getKey() + (count > 1 ? " x" + count : ""))
                        .withStyle(total >= 0 ? ChatFormatting.GREEN : ChatFormatting.RED)
                );
            }

            for (var rank : waiting.ranks) {
                player.sendSystemMessage(rank);
            }
        }
    }

    private static String signed(int amount) {
        return amount > 0 ? "+" + amount : String.valueOf(amount);
    }

    private static String why(String reason) {
        return reason == null || reason.isEmpty() ? "" : " (" + reason + ")";
    }

    // ------------------------------------------------------------------------------------------------ saving

    public static ClanReputation load(CompoundTag tag, HolderLookup.Provider registries) {
        var ledger = new ClanReputation();
        var list = tag.getList("players", Tag.TAG_COMPOUND);

        for (var i = 0; i < list.size(); i++) {
            var compound = list.getCompound(i);

            if (!compound.hasUUID("id")) {
                continue;
            }

            var entry = ledger.entry(compound.getUUID("id"));
            var points = compound.getCompound("points");

            for (var clan : YautjaClan.values()) {
                if (points.contains(clan.id())) {
                    entry.points.put(clan, points.getInt(clan.id()));
                    continue;
                }

                // A clan renamed since this was saved (Pyro is now Midnight) keeps its points.
                for (var legacy : clan.legacyIds()) {
                    if (points.contains(legacy)) {
                        entry.points.put(clan, points.getInt(legacy));
                        break;
                    }
                }
            }

            entry.day = compound.getLong("day");
            var today = compound.getCompound("today");

            for (var key : today.getAllKeys()) {
                entry.today.put(key, today.getInt(key));
            }
        }

        return ledger;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        var list = new ListTag();

        entries.forEach((id, entry) -> {
            var compound = new CompoundTag();
            compound.putUUID("id", id);
            var points = new CompoundTag();
            entry.points.forEach((clan, value) -> points.putInt(clan.id(), value));
            compound.put("points", points);
            compound.putLong("day", entry.day);
            var today = new CompoundTag();
            entry.today.forEach(today::putInt);
            compound.put("today", today);
            list.add(compound);
        });

        tag.put("players", list);
        return tag;
    }
}
