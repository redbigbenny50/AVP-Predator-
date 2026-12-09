package com.predator.common.gameplay.arena.menu;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * A filter-style slot for loadout gear: it shows a template and never holds a real item. The menu's {@code clicked}
 * records a copy of the cursor stack and leaves the cursor alone; vanilla can never move items in or out.
 */
public class GhostSlot extends Slot {

    public GhostSlot(Container container, int index, int x, int y) {
        super(container, index, x, y);
    }

    @Override
    public boolean mayPickup(@NotNull Player player) {
        return false;
    }

    @Override
    public boolean mayPlace(@NotNull ItemStack stack) {
        return false;
    }
}
