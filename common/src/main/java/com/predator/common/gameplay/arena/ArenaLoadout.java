package com.predator.common.gameplay.arena;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * One named arena loadout: templates only (virtual, like a pipe filter; nothing is stored or spent). Slot order: 0-3
 * armour (head, chest, legs, feet), 4 offhand, 5-13 hotbar, 14-31 pack.
 */
public final class ArenaLoadout {

    public static final int ARMOR = 0;

    public static final int OFFHAND = 4;

    public static final int HOTBAR = 5;

    public static final int PACK = 14;

    public static final int SIZE = 32;

    public static final int NAME_MAX = 24;

    private String name;

    private final NonNullList<ItemStack> slots = NonNullList.withSize(SIZE, ItemStack.EMPTY);

    private boolean infiniteAmmo;

    /** Saved entries for items whose mod is not installed: kept and written back, never shown or dropped. */
    private final net.minecraft.nbt.ListTag unread = new net.minecraft.nbt.ListTag();

    public ArenaLoadout(String name) {
        this.name = clean(name);
    }

    public static String clean(String name) {
        var trimmed = name == null ? "" : name.strip();

        if (trimmed.isEmpty()) {
            trimmed = "Loadout";
        }

        return trimmed.length() > NAME_MAX ? trimmed.substring(0, NAME_MAX) : trimmed;
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        this.name = clean(name);
    }

    public NonNullList<ItemStack> slots() {
        return slots;
    }

    public boolean infiniteAmmo() {
        return infiniteAmmo;
    }

    public void setInfiniteAmmo(boolean infiniteAmmo) {
        this.infiniteAmmo = infiniteAmmo;
    }

    /** Sets a slot from a template (a copy; refused items leave it unchanged). {@return whether it was accepted} */
    public boolean set(int slot, ItemStack template) {
        if (slot < 0 || slot >= SIZE) {
            return false;
        }

        if (template.isEmpty()) {
            slots.set(slot, ItemStack.EMPTY);
            return true;
        }

        if (!ArenaItems.allowedInLoadout(template)) {
            return false;
        }

        slots.set(slot, template.copy());
        return true;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putString("name", name);
        tag.putBoolean("infinite_ammo", infiniteAmmo);
        com.blib.api.common.inventory.v1.UnreadItems.saveAllItems(tag, slots, true, registries, unread);
        return tag;
    }

    public static ArenaLoadout load(CompoundTag tag, HolderLookup.Provider registries) {
        var loadout = new ArenaLoadout(tag.getString("name"));
        loadout.infiniteAmmo = tag.getBoolean("infinite_ammo");
        com.blib.api.common.inventory.v1.UnreadItems.loadAllItems(tag, loadout.slots, registries, loadout.unread);
        return loadout;
    }
}
