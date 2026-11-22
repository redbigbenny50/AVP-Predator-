package com.predator.common.gameplay.workstation;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 8 - the base of the work-at-once workstation menus (Metalsmith, Butcher, Spirit Totem, Tracker).
 * <ul>
 * <li>Their slots live in a plain container owned by the menu. Everything left in them when the screen closes goes back
 * to the player, exactly like an anvil or grindstone, so nothing is ever stored in the world.</li>
 * <li>The screen talks to the server only through vanilla menu buttons ({@link #clickMenuButton}).</li>
 * <li>Valid while the player is within reach of the station and the station block is still there.</li>
 * </ul>
 * The player's inventory uses the standard 176-wide layout at (8, 100), hotbar at 158 - the approved mocks'.
 */
public abstract class StationMenu extends AbstractContainerMenu {

    public static final int INVENTORY_X = 8;

    public static final int INVENTORY_Y = 100;

    public static final int HOTBAR_Y = 158;

    protected final ContainerLevelAccess access;

    protected final Player player;

    /** The station's own slots. */
    protected final Container station;

    private final int stationSize;

    private final Block block;

    protected StationMenu(
        MenuType<?> type,
        int containerId,
        Inventory inventory,
        ContainerLevelAccess access,
        int stationSize,
        Block block
    ) {
        super(type, containerId);
        this.access = access;
        this.player = inventory.player;
        this.stationSize = stationSize;
        this.block = block;
        this.station = new SimpleContainer(stationSize) {

            @Override
            public void setChanged() {
                super.setChanged();
                StationMenu.this.slotsChanged(this);
            }
        };
    }

    /** Adds the player's three rows and hotbar. Call after the station's own slots, so they are numbered first. */
    protected void addInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }

        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, HOTBAR_Y));
        }
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        var slot = slots.get(index);

        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        var stack = slot.getItem();
        var original = stack.copy();

        if (index < stationSize) {
            if (!moveItemStackTo(stack, stationSize, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Into the first station slot that takes it.
            var moved = false;

            for (int target = 0; target < stationSize && !moved; target++) {
                moved = slots.get(target).mayPlace(stack) && moveItemStackTo(stack, target, target + 1, false);
            }

            if (!moved) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }

        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return stillValid(access, player, block);
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);

        if (player.level().isClientSide) {
            return;
        }

        for (int slot = 0; slot < stationSize; slot++) {
            var stack = station.removeItemNoUpdate(slot);

            if (stack.isEmpty()) {
                continue;
            }

            if (player.isAlive() && !(player instanceof ServerPlayer serverPlayer && serverPlayer.hasDisconnected())) {
                player.getInventory().placeItemBackInInventory(stack);
            } else {
                player.drop(stack, false);
            }
        }
    }
}
