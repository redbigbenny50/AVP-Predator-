package com.predator.common.gameplay.workstation.bounty;

import com.predator.common.config.YautjaHonorConfig;
import com.predator.common.gameplay.hunt.HonorLedger;
import com.predator.common.gameplay.hunt.YautjaHonor;
import com.predator.common.registry.init.PredatorDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Tracker's bounties. Three offers from the player's tier, the same at every Tracker Table until one is taken, then
 * a fresh roll seeded by the player and their taken count (so nothing is stored). A kill by the player anywhere counts
 * toward their first unfinished Bounty Map for that quarry; the last kill pays the honor and uses up the map.
 */
public final class Bounties extends SavedData {

    private static final String FILE_ID = "avp_predator_bounties";

    public static final int OFFERS = 3;

    private final Map<UUID, Integer> taken = new HashMap<>();

    /** The in-game day each player last took a bounty on, and how many they took that day. */
    private final Map<UUID, Long> takenDay = new HashMap<>();

    private final Map<UUID, Integer> takenToday = new HashMap<>();

    public record Offer(
        BountyQuarry quarry,
        int need
    ) {

        public Bounty bounty() {
            return new Bounty(quarry.name(), need, 0, quarry.honor());
        }
    }

    /**
     * The data fixer must not be null: {@code DimensionDataStorage.readTagFromDisk} uses it unchecked, so a null one
     * crashes the second time the world loads.
     */
    public static Bounties get(MinecraftServer server) {
        return server.overworld()
            .getDataStorage()
            .computeIfAbsent(
                new SavedData.Factory<>(Bounties::new, Bounties::load, net.minecraft.util.datafix.DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES),
                FILE_ID
            );
    }

    /** {@return 1, 2 or 3 from the player's Jungle Clan rank} */
    public static int tier(MinecraftServer server, UUID player) {
        // Below Worthy tier 1, Worthy and Honored tier 2, Proven and above tier 3. Read from saved rep, so it works
        // offline.
        var rank = com.predator.common.gameplay.clan.ClanRank.of(
            com.predator.common.gameplay.clan.ClanReputation.get(server)
                .entry(player)
                .points(com.predator.common.gameplay.clan.YautjaClan.JUNGLE)
        );

        return rank.ordinal() >= com.predator.common.gameplay.clan.ClanRank.PROVEN.ordinal()
            ? 3
            : rank.ordinal() >= com.predator.common.gameplay.clan.ClanRank.WORTHY.ordinal() ? 2 : 1;
    }

    /** The three bounties this player is offered right now. */
    public List<Offer> offers(MinecraftServer server, UUID player) {
        var tier = tier(server, player);
        var random = RandomSource.create(
            player.getMostSignificantBits() ^ player.getLeastSignificantBits() * 31L + taken.getOrDefault(player, 0) * 7919L
        );
        var pool = new ArrayList<BountyQuarry>();

        for (var quarry : BountyQuarry.values()) {
            if (quarry.tier() == tier && quarry.available()) {
                pool.add(quarry);
            }
        }

        // Too few at this tier (a pack without avp_alien): fill from the tiers below.
        for (int lower = tier - 1; lower >= 1 && pool.size() < OFFERS; lower--) {
            for (var quarry : BountyQuarry.values()) {
                if (quarry.tier() == lower && quarry.available()) {
                    pool.add(quarry);
                }
            }
        }

        var offers = new ArrayList<Offer>();

        while (offers.size() < OFFERS && !pool.isEmpty()) {
            var quarry = pool.remove(random.nextInt(pool.size()));
            offers.add(new Offer(quarry, quarry.min() + random.nextInt(quarry.max() - quarry.min() + 1)));
        }

        return offers;
    }

    /** Admin: today's bounty count starts again. */
    public void resetToday(UUID player) {
        takenToday.remove(player);
        takenDay.remove(player);
        setDirty();
    }

    /** One was taken: the next offers are a fresh roll, and it counts toward today's limit. */
    public void took(MinecraftServer server, UUID player) {
        taken.merge(player, 1, Integer::sum);
        var today = day(server);
        var last = takenDay.get(player);

        if (last == null || last != today) {
            takenDay.put(player, today);
            takenToday.put(player, 1);
        } else {
            takenToday.merge(player, 1, Integer::sum);
        }

        setDirty();
    }

    // ------------------------------------------------------------------------------------------------------------
    // The daily limit on taking bounties.
    // ------------------------------------------------------------------------------------------------------------

    /** The overworld's day number, the same clock the hunt challenges use. */
    private static long day(MinecraftServer server) {
        return com.predator.common.gameplay.hunt.HuntChallenges.today(server);
    }

    /**
     * {@return how many more bounties this player may take today, or -1 when the limit is off} The limit is on taking:
     * maps already held always pay. A different day number (a new day, or the clock set back) restarts the count.
     */
    public int leftToday(MinecraftServer server, UUID player) {
        var limit = YautjaHonorConfig.bountyDailyLimit();

        if (limit <= 0) {
            return -1;
        }

        var last = takenDay.get(player);
        var used = last != null && last == day(server) ? takenToday.getOrDefault(player, 0) : 0;
        return Math.max(0, limit - used);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Kills
    // ------------------------------------------------------------------------------------------------------------

    /** {@code victim} was killed by {@code player}: counts toward their first unfinished Bounty Map for it. */
    public static void onKill(ServerPlayer player, LivingEntity victim) {
        // Arena kills are not real hunts: they never count toward a bounty.
        if (com.predator.common.gameplay.arena.ArenaFights.isArenaMob(victim)) {
            return;
        }

        var inventory = player.getInventory();

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);
            var bounty = stack.get(PredatorDataComponents.BOUNTY.get());

            if (bounty == null || bounty.complete()) {
                continue;
            }

            var quarry = BountyQuarry.byId(bounty.quarry());

            if (quarry == null || !quarry.matches(victim.getType())) {
                continue;
            }

            var next = bounty.killed();

            if (!next.complete()) {
                stack.set(PredatorDataComponents.BOUNTY.get(), next);
                player.displayClientMessage(
                    Component.translatable(
                        "message.avp_predator.bounty.progress",
                        quarry.label(next.need()),
                        next.done(),
                        next.need()
                    ).withStyle(ChatFormatting.GOLD),
                    true
                );
                return;
            }

            // The last kill: pay the honor and use the map up.
            stack.shrink(1);
            HonorLedger.get(player.server).add(player.getUUID(), next.honor(), YautjaHonorConfig.unlockThreshold());
            YautjaHonor.awardWorthyIfDue(player);
            player.displayClientMessage(
                Component.translatable(
                    "message.avp_predator.bounty.complete",
                    quarry.label(next.need()),
                    next.honor()
                ).withStyle(ChatFormatting.GOLD),
                false
            );
            player.level()
                .playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6F, 1.2F);
            return;
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Save / load
    // ------------------------------------------------------------------------------------------------------------

    public static Bounties load(CompoundTag tag, HolderLookup.Provider registries) {
        var bounties = new Bounties();
        var counts = tag.getCompound("taken");

        for (var key : counts.getAllKeys()) {
            try {
                bounties.taken.put(UUID.fromString(key), counts.getInt(key));
            } catch (IllegalArgumentException ignored) {
                // A malformed key from a hand-edited file: skip it rather than fail the load.
            }
        }

        var today = tag.getCompound("today");

        for (var key : today.getAllKeys()) {
            try {
                var id = UUID.fromString(key);
                var entry = today.getCompound(key);
                bounties.takenDay.put(id, entry.getLong("day"));
                bounties.takenToday.put(id, entry.getInt("count"));
            } catch (IllegalArgumentException ignored) {
                // A malformed key from a hand-edited file: skip it rather than fail the load.
            }
        }

        return bounties;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        var counts = new CompoundTag();
        taken.forEach((player, count) -> counts.putInt(player.toString(), count));
        tag.put("taken", counts);
        var today = new CompoundTag();
        takenDay.forEach((player, day) -> {
            var entry = new CompoundTag();
            entry.putLong("day", day);
            entry.putInt("count", takenToday.getOrDefault(player, 0));
            today.put(player.toString(), entry);
        });
        tag.put("today", today);
        return tag;
    }
}
