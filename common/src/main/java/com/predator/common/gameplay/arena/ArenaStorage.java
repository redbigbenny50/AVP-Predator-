package com.predator.common.gameplay.arena;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Nov 8 - each player's gear while they fight with a loadout: [stated] "your gear is stored in a virtual storage".
 * Saved with the world (the overworld's data, so one storage per world whatever dimension the arena is in), so a crash
 * or a disconnect mid-fight never costs anyone their gear - and {@code /avp arena storage} can always hand it back.
 * <p>
 * Each stored stack remembers the inventory slot it came from (vanilla's numbering: 0-35 the main inventory, 36-39
 * armour, 40 the offhand), so a restore puts everything back where it was.
 */
public final class ArenaStorage extends SavedData {

    private static final String FILE_ID = "avp_predator_arena_storage";

    /** A stored stack and the slot it came from. */
    public record Stored(
        int slot,
        ItemStack stack
    ) {}

    private final Map<UUID, List<Stored>> stored = new HashMap<>();

    /**
     * Each fighter's experience when the fight began (level, progress, total). Whatever they gain or spend inside -
     * fishing, a grindstone, a bottle o' enchanting copied from a loadout - is set back to this when they leave, so no
     * experience is ever made from infinite arena gear.
     */
    private final Map<UUID, float[]> experience = new HashMap<>();

    /** Players looking at their storage chest right now: the stranded-gear sweep must not hand gear back under them. */
    private static final java.util.Set<UUID> VIEWING = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static void viewing(UUID player, boolean open) {
        if (open) {
            VIEWING.add(player);
        } else {
            VIEWING.remove(player);
        }
    }

    public static boolean isViewing(UUID player) {
        return VIEWING.contains(player);
    }

    /**
     * Fighters who left a fight without being released in person (logged out): what they hold when next seen came from
     * the arena and is wiped before their gear comes back. Saved.
     */
    private final java.util.Set<UUID> wipe = new java.util.HashSet<>();

    public void markWipe(UUID player) {
        wipe.add(player);
        setDirty();
    }

    /** {@return whether this player's inventory must be wiped before a restore} (and forgets it) */
    public boolean takeWipe(UUID player) {
        var marked = wipe.remove(player);

        if (marked) {
            setDirty();
        }

        return marked;
    }

    public static ArenaStorage get(MinecraftServer server) {
        return server.overworld()
            .getDataStorage()
            .computeIfAbsent(
                new SavedData.Factory<>(ArenaStorage::new, ArenaStorage::load, DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES),
                FILE_ID
            );
    }

    public List<Stored> of(UUID player) {
        return stored.getOrDefault(player, List.of());
    }

    public boolean has(UUID player) {
        return !of(player).isEmpty() || experience.containsKey(player) || wipe.contains(player);
    }

    /**
     * Moves the player's whole inventory into storage and leaves it empty. Anything already stored (a fight whose
     * restore failed) stays: the new gear is added after it, never written over it.
     */
    public void store(ServerPlayer player) {
        var inventory = player.getInventory();
        var list = stored.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);

            // An arena-only item is never stored: it would come back out of the arena with its owner.
            if (!stack.isEmpty() && !ArenaItems.isArenaItem(stack)) {
                list.add(new Stored(slot, stack.copy()));
            }
        }

        inventory.clearContent();

        // The experience they walk in with (kept from an earlier fight whose restore did not finish, if any).
        experience.putIfAbsent(player.getUUID(), new float[] { player.experienceLevel, player.experienceProgress, player.totalExperience });
        player.inventoryMenu.broadcastChanges();
        setDirty();
    }

    /** Removes every arena-only item the player holds, the stack on their cursor included. */
    public static void stripArenaItems(ServerPlayer player) {
        var inventory = player.getInventory();

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (ArenaItems.isArenaItem(inventory.getItem(slot))) {
                inventory.setItem(slot, ItemStack.EMPTY);
            }
        }

        if (ArenaItems.isArenaItem(player.containerMenu.getCarried())) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }

        player.inventoryMenu.broadcastChanges();
    }

    /**
     * Puts the stored gear back: into its own slot when free, else anywhere free. Whatever finds no room stays stored
     * for {@code /avp arena storage}. {@return whether everything came back}
     * <p>
     * ⚠ A fighter's whole inventory is wiped first, not just the arena-marked items: their real gear was all stored
     * when the fight began, so everything they hold now came from the arena - including anything CRAFTED from arena
     * gear (the 2x2 grid, a crafting table), which carries no mark. Wiping only marked items let a loadout of blaze
     * rods become real blaze powder. {@code wipe} is false for the plain stranded-gear sweep of someone not leaving a
     * fight.
     */
    public boolean restore(ServerPlayer player, boolean wipe) {
        if (wipe) {
            player.getInventory().clearContent();

            if (!player.containerMenu.getCarried().isEmpty()) {
                player.containerMenu.setCarried(ItemStack.EMPTY);
            }
        } else {
            stripArenaItems(player);
        }

        var xp = experience.remove(player.getUUID());

        if (xp != null) {
            player.setExperienceLevels((int) xp[0]);
            player.experienceProgress = xp[1];
            player.totalExperience = (int) xp[2];
            player.setExperiencePoints(Math.round(xp[1] * player.getXpNeededForNextLevel()));
            setDirty();
        }

        var list = stored.get(player.getUUID());

        if (list == null || list.isEmpty()) {
            return true;
        }

        var inventory = player.getInventory();
        var left = new ArrayList<Stored>();

        for (var entry : list) {
            var stack = entry.stack().copy();

            if (entry.slot() >= 0 && entry.slot() < inventory.getContainerSize() && inventory.getItem(entry.slot()).isEmpty()) {
                inventory.setItem(entry.slot(), stack);
                continue;
            }

            // Anywhere free; whatever does not fit stays stored.
            inventory.add(stack);

            if (!stack.isEmpty()) {
                left.add(new Stored(entry.slot(), stack));
            }
        }

        if (left.isEmpty()) {
            stored.remove(player.getUUID());
        } else {
            stored.put(player.getUUID(), left);
        }

        player.inventoryMenu.broadcastChanges();
        setDirty();
        return left.isEmpty();
    }

    /** Replaces what is stored for a player (the storage view writes back what was left in it). */
    public void set(UUID player, List<Stored> list) {
        if (list.isEmpty()) {
            stored.remove(player);
        } else {
            stored.put(player, new ArrayList<>(list));
        }

        setDirty();
    }

    public static ArenaStorage load(CompoundTag tag, HolderLookup.Provider registries) {
        var storage = new ArenaStorage();

        for (var entry : tag.getList("wipe", Tag.TAG_COMPOUND)) {
            var id = (CompoundTag) entry;

            if (id.hasUUID("id")) {
                storage.wipe.add(id.getUUID("id"));
            }
        }

        for (var entry : tag.getList("experience", Tag.TAG_COMPOUND)) {
            var xp = (CompoundTag) entry;

            if (xp.hasUUID("id")) {
                storage.experience.put(xp.getUUID("id"), new float[] { xp.getInt("level"), xp.getFloat("progress"), xp.getInt("total") });
            }
        }

        for (var entry : tag.getList("players", Tag.TAG_COMPOUND)) {
            var player = (CompoundTag) entry;
            var list = new ArrayList<Stored>();

            for (var item : player.getList("items", Tag.TAG_COMPOUND)) {
                var itemTag = (CompoundTag) item;
                ItemStack.parse(registries, itemTag.getCompound("stack"))
                    .ifPresent(stack -> list.add(new Stored(itemTag.getInt("slot"), stack)));
            }

            if (!list.isEmpty() && player.hasUUID("id")) {
                storage.stored.put(player.getUUID("id"), list);
            }
        }

        return storage;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        var players = new ListTag();

        for (var entry : stored.entrySet()) {
            var player = new CompoundTag();
            player.putUUID("id", entry.getKey());
            var items = new ListTag();

            for (var item : entry.getValue()) {
                if (item.stack().isEmpty()) {
                    continue;
                }

                var itemTag = new CompoundTag();
                itemTag.putInt("slot", item.slot());
                itemTag.put("stack", item.stack().save(registries));
                items.add(itemTag);
            }

            player.put("items", items);
            players.add(player);
        }

        tag.put("players", players);
        var xpList = new ListTag();

        for (var entry : experience.entrySet()) {
            var xp = new CompoundTag();
            xp.putUUID("id", entry.getKey());
            xp.putInt("level", (int) entry.getValue()[0]);
            xp.putFloat("progress", entry.getValue()[1]);
            xp.putInt("total", (int) entry.getValue()[2]);
            xpList.add(xp);
        }

        tag.put("experience", xpList);
        var wipeList = new ListTag();

        for (var id : wipe) {
            var entry = new CompoundTag();
            entry.putUUID("id", id);
            wipeList.add(entry);
        }

        tag.put("wipe", wipeList);
        return tag;
    }

    /** Vanilla's inventory size, for callers that check slot numbers. */
    public static int inventorySize() {
        return Inventory.INVENTORY_SIZE + 5;
    }
}
