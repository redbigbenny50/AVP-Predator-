package com.predator.common.gameplay.arena;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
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
 * Each player's real gear while they fight with an arena loadout. Saved in the overworld's data, so a crash or
 * disconnect mid-fight never loses it and {@code /avp arena storage} can hand it back. Each stack remembers its vanilla
 * slot (0-35 main, 36-39 armour, 40 offhand) so a restore puts it back in place.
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
     * Stored entries whose item's mod is not installed, kept as saved per player and written back, so a player's own
     * gear returns with the mod. They used to be skipped on load and so deleted at the next save.
     */
    private final Map<UUID, ListTag> unread = new HashMap<>();

    /**
     * Each fighter's experience when the fight began (level, progress, total), restored when they leave so arena gear
     * can never be turned into experience.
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
                new SavedData.Factory<>(ArenaStorage::new, ArenaStorage::load, null),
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
        // A storage view still open is closed first, so it writes its list back now. Closed later, its old list
        // replaced storage and the gear stored here was lost.
        if (VIEWING.contains(player.getUUID())) {
            player.closeContainer();
        }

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

        // The stack on the cursor and the 2x2 crafting grid are not inventory slots. Closing the screen at the start of
        // the fight would drop them back into the emptied inventory and the end-of-fight wipe would delete them, so
        // they are stored too (slot -1: put back anywhere free).
        var carried = player.containerMenu.getCarried();

        if (!carried.isEmpty()) {
            if (!ArenaItems.isArenaItem(carried)) {
                list.add(new Stored(-1, carried.copy()));
            }

            player.containerMenu.setCarried(ItemStack.EMPTY);
        }

        var craftSlots = player.inventoryMenu.getCraftSlots();

        for (int slot = 0; slot < craftSlots.getContainerSize(); slot++) {
            var stack = craftSlots.getItem(slot);

            if (!stack.isEmpty()) {
                if (!ArenaItems.isArenaItem(stack)) {
                    list.add(new Stored(-1, stack.copy()));
                }

                craftSlots.setItem(slot, ItemStack.EMPTY);
            }
        }

        // The experience they walk in with (kept from an earlier fight whose restore did not finish, if any).
        experience.putIfAbsent(player.getUUID(), new float[] { player.experienceLevel, player.experienceProgress, player.totalExperience });
        player.inventoryMenu.broadcastChanges();
        setDirty();
    }

    /**
     * Removes every arena-only item the player holds, the stack on their cursor and in their 2x2 crafting grid
     * included.
     */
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

        var craftSlots = player.inventoryMenu.getCraftSlots();

        for (int slot = 0; slot < craftSlots.getContainerSize(); slot++) {
            if (ArenaItems.isArenaItem(craftSlots.getItem(slot))) {
                craftSlots.setItem(slot, ItemStack.EMPTY);
            }
        }

        player.inventoryMenu.broadcastChanges();
    }

    /**
     * {@return whether everything came back} Puts stored gear back into its own slot when free, else anywhere free;
     * what does not fit stays stored. With {@code wipe}, the whole inventory is cleared first, since anything crafted
     * from arena gear carries no mark. The stranded-gear sweep passes false.
     */
    public boolean restore(ServerPlayer player, boolean wipe) {
        if (wipe) {
            player.getInventory().clearContent();

            if (!player.containerMenu.getCarried().isEmpty()) {
                player.containerMenu.setCarried(ItemStack.EMPTY);
            }

            // The 2x2 crafting grid hands its items back to the inventory when the screen closes, so arena gear left
            // there would come out after the wipe.
            player.inventoryMenu.getCraftSlots().clearContent();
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

            var kept = new ListTag();

            for (var item : player.getList("items", Tag.TAG_COMPOUND)) {
                var itemTag = (CompoundTag) item;
                var parsed = ItemStack.parse(registries, itemTag.getCompound("stack"));

                if (parsed.isPresent()) {
                    list.add(new Stored(itemTag.getInt("slot"), parsed.get()));
                } else {
                    kept.add(itemTag.copy());
                }
            }

            if (!list.isEmpty() && player.hasUUID("id")) {
                storage.stored.put(player.getUUID("id"), list);
            }

            if (!kept.isEmpty() && player.hasUUID("id")) {
                storage.unread.put(player.getUUID("id"), kept);
            }
        }

        return storage;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        var players = new ListTag();
        var ids = new java.util.LinkedHashSet<UUID>(stored.keySet());
        ids.addAll(unread.keySet());

        for (var id : ids) {
            var player = new CompoundTag();
            player.putUUID("id", id);
            var items = new ListTag();

            for (var item : stored.getOrDefault(id, List.of())) {
                if (item.stack().isEmpty()) {
                    continue;
                }

                var itemTag = new CompoundTag();
                itemTag.putInt("slot", item.slot());
                itemTag.put("stack", item.stack().save(registries));
                items.add(itemTag);
            }

            for (var keptEntry : unread.getOrDefault(id, new ListTag())) {
                items.add(keptEntry.copy());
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

    /** Slots in the stored numbering: main inventory, armour and offhand (41). */
    public static int inventorySize() {
        return Inventory.INVENTORY_SIZE + 5;
    }
}
