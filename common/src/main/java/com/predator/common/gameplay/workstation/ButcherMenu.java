package com.predator.common.gameplay.workstation;

import com.predator.common.gameplay.workstation.feast.FeastMeat;
import com.predator.common.gameplay.wright.piece.StonePieces;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.PredatorMenuTypes;
import com.predator.common.registry.init.item.PredatorBlockItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Nov 8 - the Butcher Block: the Hunter's Feast. Every position is the approved mock's (176x182).
 * <ul>
 * <li>MEATS (14,32 / 50 / 68): up to three DIFFERENT cooked meats, {@value FeastMeat#PER_FEAST} of each.</li>
 * <li>PLATE (40,51): a jungle slab.</li>
 * <li>COOK puts the feast in the output (74,51), using the meats and the plate.</li>
 * </ul>
 */
public class ButcherMenu extends StationMenu {

    public static final int MEAT_SLOTS = 3;

    public static final int PLATE = 3;

    public static final int OUTPUT = 4;

    public static final int BUTTON_COOK = 0;

    /** Why COOK is not ready - or READY. */
    public enum State {
        NO_MEAT,
        SAME_MEAT,
        NEED_MORE,
        NO_PLATE,
        OUTPUT_FULL,
        READY
    }

    public ButcherMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, ContainerLevelAccess.NULL);
    }

    public ButcherMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
        super(PredatorMenuTypes.butcherBlock(), containerId, inventory, access, 5, StonePieces.byId("butcher_block"));

        for (int meat = 0; meat < MEAT_SLOTS; meat++) {
            addSlot(new Slot(station, meat, 14, 32 + meat * 18) {

                @Override
                public boolean mayPlace(@NotNull ItemStack stack) {
                    return FeastMeat.of(stack) != null;
                }
            });
        }

        addSlot(new Slot(station, PLATE, 40, 51) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.is(Items.JUNGLE_SLAB);
            }
        });
        addSlot(new Slot(station, OUTPUT, 74, 51) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }
        });
        addInventory(inventory);
    }

    /** {@return the meats in the slots, in slot order, empty slots skipped} */
    public List<FeastMeat> meats() {
        var meats = new ArrayList<FeastMeat>();

        for (int slot = 0; slot < MEAT_SLOTS; slot++) {
            var meat = FeastMeat.of(getSlot(slot).getItem());

            if (meat != null) {
                meats.add(meat);
            }
        }

        return meats;
    }

    public State state() {
        var meats = meats();

        if (meats.isEmpty()) {
            return State.NO_MEAT;
        }

        if (meats.stream().distinct().count() < meats.size()) {
            return State.SAME_MEAT;
        }

        for (int slot = 0; slot < MEAT_SLOTS; slot++) {
            var stack = getSlot(slot).getItem();

            if (!stack.isEmpty() && stack.getCount() < FeastMeat.PER_FEAST) {
                return State.NEED_MORE;
            }
        }

        if (!getSlot(PLATE).getItem().is(Items.JUNGLE_SLAB)) {
            return State.NO_PLATE;
        }

        return getSlot(OUTPUT).getItem().isEmpty() ? State.READY : State.OUTPUT_FULL;
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        if (id != BUTTON_COOK || state() != State.READY) {
            return false;
        }

        var items = new ArrayList<Item>();

        for (int slot = 0; slot < MEAT_SLOTS; slot++) {
            var stack = station.getItem(slot);

            if (!stack.isEmpty()) {
                items.add(stack.getItem());
                station.removeItem(slot, FeastMeat.PER_FEAST);
            }
        }

        station.removeItem(PLATE, 1);
        var feast = new ItemStack(PredatorBlockItems.HUNTERS_FEAST.get());
        feast.set(PredatorDataComponents.FEAST_MEATS.get(), List.copyOf(items));
        station.setItem(OUTPUT, feast);
        access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.SMOKER_SMOKE, SoundSource.BLOCKS, 1.0F, 1.0F));
        broadcastChanges();
        return true;
    }
}
