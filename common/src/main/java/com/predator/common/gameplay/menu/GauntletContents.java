package com.predator.common.gameplay.menu;

import com.predator.common.gameplay.item.gauntlet.GauntletAmmo;
import com.predator.common.registry.init.PredatorDataComponents;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.jetbrains.annotations.NotNull;

/**
 * The gauntlet's six slots, backed by the item stack itself: slots 0-4 are the ammunition strip, slot 5 the cloak
 * housing. There is no cached copy: every read parses the component and every write saves it at once, so the several
 * instances built over one stack (menu, launcher, ammo cycler, cloak, open handler) can never disagree or duplicate.
 */
public class GauntletContents implements Container {

    public static final int AMMO_SLOTS = 5;

    public static final int CLOAK_SLOT = 5;

    public static final int SIZE = 6;

    private final ItemStack gauntlet;

    public GauntletContents(ItemStack gauntlet) {
        this.gauntlet = gauntlet;
    }

    /** Fresh every call. Never cache the result. */
    private NonNullList<ItemStack> read() {
        var items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        var stored = gauntlet.get(PredatorDataComponents.GAUNTLET_CONTENTS.get());

        if (stored != null) {
            stored.copyInto(items);
        }

        return items;
    }

    private void write(NonNullList<ItemStack> items) {
        gauntlet.set(PredatorDataComponents.GAUNTLET_CONTENTS.get(), ItemContainerContents.fromItems(items));
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        return read().stream().allMatch(ItemStack::isEmpty);
    }

    /**
     * Returns a parsed copy, so mutating it does nothing. Every real change goes through {@link #setItem} or
     * {@link #removeItem}, and {@link #setChanged()} is a no-op so it cannot re-save stale data.
     */
    @Override
    public @NotNull ItemStack getItem(int slot) {
        return read().get(slot);
    }

    @Override
    public @NotNull ItemStack removeItem(int slot, int amount) {
        var items = read();
        var removed = ContainerHelper.removeItem(items, slot, amount);

        if (!removed.isEmpty()) {
            write(items);
        }

        return removed;
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slot) {
        var items = read();
        var removed = ContainerHelper.takeItem(items, slot);

        write(items);

        return removed;
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        var items = read();

        items.set(slot, stack);
        write(items);
    }

    /** A no-op: nothing is pending, and re-writing could undo a change another instance just made. */
    @Override
    public void setChanged() {}

    /** Always true: the container lives on a stack in the player's own hand. */
    @Override
    public boolean stillValid(@NotNull Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        write(NonNullList.withSize(SIZE, ItemStack.EMPTY));
    }

    /** {@return how many rounds of this type are loaded in the ammunition strip (never the cloak housing)} */
    public int countOf(GauntletAmmo ammo) {
        if (ammo.itemPath() == null) {
            return 0;
        }

        var items = read();
        var total = 0;

        for (var slot = 0; slot < AMMO_SLOTS; slot++) {
            if (matches(items.get(slot), ammo)) {
                total += items.get(slot).getCount();
            }
        }

        return total;
    }

    /** {@return the first strip slot holding this type, or -1} */
    public int firstSlotOf(GauntletAmmo ammo) {
        var items = read();

        for (var slot = 0; slot < AMMO_SLOTS; slot++) {
            if (matches(items.get(slot), ammo)) {
                return slot;
            }
        }

        return -1;
    }

    /**
     * By registry path, so the ammo enum never imports the item registry. The caster matches by kind instead, so any
     * hand caster (including {@code wolf_hand_caster}) counts.
     */
    public static boolean matches(ItemStack stack, GauntletAmmo ammo) {
        if (stack.isEmpty() || ammo.itemPath() == null) {
            return false;
        }

        if (ammo == GauntletAmmo.PLASMA_CASTER) {
            return stack.getItem() instanceof com.predator.common.gameplay.item.HandCasterItem;
        }

        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());

        return "avp_predator".equals(key.getNamespace()) && ammo.itemPath().equals(key.getPath());
    }
}
