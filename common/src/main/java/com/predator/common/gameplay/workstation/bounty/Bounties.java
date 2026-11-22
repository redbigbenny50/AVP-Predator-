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
 * Nov 8 - the Tracker's bounties. [stated] "put a map in the gui and it gives you 3 bounties to choose from like a
 * enchanting table you complete them for honor"; kills count anywhere in the world; honor is granted on the last kill.
 * <ul>
 * <li>Offers: three bounties from the hunter's tier, the same at every Tracker Table until one is taken, then a fresh
 * three (an enchanting table's reshuffle). The roll is seeded by the player and how many they have taken, so it
 * survives relogs without storing the offers.</li>
 * <li>Tier: from honor - below a third of the hunt threshold tier 1, below two thirds tier 2, else tier 3.</li>
 * <li>A kill by the player (or their arrow, trident...) counts toward the first unfinished Bounty Map in their
 * inventory for that quarry. The last kill pays the honor and uses the map up.</li>
 * </ul>
 */
public final class Bounties extends SavedData {

    private static final String FILE_ID = "avp_predator_bounties";

    public static final int OFFERS = 3;

    private final Map<UUID, Integer> taken = new HashMap<>();

    public record Offer(
        BountyQuarry quarry,
        int need
    ) {

        public Bounty bounty() {
            return new Bounty(quarry.name(), need, 0, quarry.honor());
        }
    }

    /**
     * ⚠ The data fixer must not be null: vanilla's {@code DimensionDataStorage.readTagFromDisk} calls it with no null
     * check (checked in its bytecode), so a null one crashes the SECOND time the world loads. Same type as HonorLedger.
     */
    public static Bounties get(MinecraftServer server) {
        return server.overworld()
            .getDataStorage()
            .computeIfAbsent(
                new SavedData.Factory<>(Bounties::new, Bounties::load, net.minecraft.util.datafix.DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES),
                FILE_ID
            );
    }

    /** {@return 1, 2 or 3 from the player's honor} */
    public static int tier(MinecraftServer server, UUID player) {
        var honor = HonorLedger.get(server).entry(player).honor();
        var threshold = Math.max(3, YautjaHonorConfig.unlockThreshold());

        if (honor < threshold / 3) {
            return 1;
        }

        return honor < threshold * 2 / 3 ? 2 : 3;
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

    /** One was taken: the next offers are a fresh roll. */
    public void took(UUID player) {
        taken.merge(player, 1, Integer::sum);
        setDirty();
    }

    // ------------------------------------------------------------------------------------------------------------
    // Kills
    // ------------------------------------------------------------------------------------------------------------

    /** {@code victim} was killed by {@code player}: counts toward their first unfinished Bounty Map for it. */
    public static void onKill(ServerPlayer player, LivingEntity victim) {
        // Nov 8 - arena kills are not real hunts (their mobs drop nothing either): they never count toward a bounty.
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

        return bounties;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        var counts = new CompoundTag();
        taken.forEach((player, count) -> counts.putInt(player.toString(), count));
        tag.put("taken", counts);
        return tag;
    }
}
