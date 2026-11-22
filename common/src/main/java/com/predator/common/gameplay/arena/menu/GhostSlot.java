package com.predator.common.gameplay.arena.menu;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 8 - a filter-style slot: [stated] "The gear you put in loadouts isnt actually stored its a virtual item like
 * filters on pipes". It shows a template and never holds a real item: the menu's {@code clicked} records a copy of the
 * cursor stack and leaves the cursor as it was. Vanilla can never take anything out of it or put anything into it.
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
