package com.predator.common.gameplay.gatherer;

import com.predator.common.registry.init.PredatorMenuTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The Gatherer Station's menu; slot positions are the approved mock's (176x182). */
public class GathererStationMenu extends AbstractContainerMenu {

    public static final int BUTTON_EMPTY = 0;

    public static final int DYE_X = 14;

    public static final int DYE_Y = 35;

    public static final int BUCKET_X = 98;

    public static final int BUCKET_Y = 63;

    public static final int OUTPUT_X = 130;

    public static final int OUTPUT_Y = 63;

    public static final int INVENTORY_X = 8;

    public static final int INVENTORY_Y = 100;

    public static final int HOTBAR_Y = 158;

    private static final int FIRST_INVENTORY = GathererStationBlockEntity.SLOT_COUNT;

    private final ContainerData data;

    private final @Nullable GathererStationBlockEntity station;

    /** Client side. */
    public GathererStationMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, null);
    }

    public GathererStationMenu(int containerId, Inventory inventory, @Nullable GathererStationBlockEntity station) {
        super(PredatorMenuTypes.gathererStation(), containerId);
        this.station = station;
        this.data = station == null ? new SimpleContainerData(3) : new ContainerData() {

            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> station.grindPercent();
                    case 1 -> station.color() == null ? -1 : station.color().getId();
                    default -> station.amount();
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return 3;
            }
        };

        Container container = station == null ? new SimpleContainer(GathererStationBlockEntity.SLOT_COUNT) : station;
        addSlot(new Slot(container, GathererStationBlockEntity.SLOT_DYE, DYE_X, DYE_Y) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.getItem() instanceof DyeItem;
            }
        });
        addSlot(new Slot(container, GathererStationBlockEntity.SLOT_BUCKET, BUCKET_X, BUCKET_Y) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.is(Items.BUCKET);
            }
        });
        addSlot(new Slot(container, GathererStationBlockEntity.SLOT_OUTPUT, OUTPUT_X, OUTPUT_Y) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }

        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, HOTBAR_Y));
        }

        addDataSlots(data);
    }

    public int grindPercent() {
        return data.get(0);
    }

    public @Nullable DyeColor color() {
        var id = data.get(1);
        return id < 0 ? null : DyeColor.byId(id);
    }

    public int amount() {
        return data.get(2);
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        if (id == BUTTON_EMPTY && station != null) {
            station.empty();
            return true;
        }

        return false;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        var slot = slots.get(index);

        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        var stack = slot.getItem();
        var original = stack.copy();

        if (index < FIRST_INVENTORY) {
            if (!moveItemStackTo(stack, FIRST_INVENTORY, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof DyeItem) {
            if (!moveItemStackTo(stack, GathererStationBlockEntity.SLOT_DYE, GathererStationBlockEntity.SLOT_DYE + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.is(Items.BUCKET)) {
            if (!moveItemStackTo(stack, GathererStationBlockEntity.SLOT_BUCKET, GathererStationBlockEntity.SLOT_BUCKET + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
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
        return station == null || station.stillValid(player);
    }
}
