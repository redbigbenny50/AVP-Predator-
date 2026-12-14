package com.predator.common.gameplay.debug.yautja;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.registry.init.PredatorMenuTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A yautja's carried slots, hand and armour, opened by a creative player for testing. Needs creative mode, an empty
 * main hand and the {@code yautjaDebugInventory} game rule (default off); otherwise the normal interaction runs. All of
 * it lives in {@code common.gameplay.debug.yautja} and {@code client.screen.debug}, plus one menu type, one game rule
 * and the hook in {@code Yautja.mobInteract}.
 */
public class YautjaInventoryMenu extends AbstractContainerMenu {

    // Item positions (a slot's frame is one pixel up-left). They must match
    // textures/gui/container/yautja_inventory.png.
    private static final int SLOT_SIZE = 18;

    private static final int ARMOR_X = 44;

    private static final int ARMOR_Y = 18;

    private static final int HAND_SLOT_X = 133;

    private static final int HAND_SLOT_Y = 45;

    private static final int RACK_X = 8;

    private static final int RACK_Y = 107;

    /** Two rows of eight. */
    private static final int RACK_COLUMNS = 8;

    private static final int PLAYER_INVENTORY_X = 8;

    private static final int PLAYER_INVENTORY_Y = 158;

    private static final int PLAYER_HOTBAR_Y = 226;

    /** Every yautja slot comes first in the menu: rack, hand, then armour - SLOT_COUNT of them. */
    private static final int YAUTJA_SLOTS = YautjaInventoryContainer.SLOT_COUNT;

    private final Container container;

    private final @Nullable Yautja yautja;

    /**
     * The yautja's entity id, synced to the client so the screen can name what it is holding. Split into low and high
     * 16 bits: vanilla sends a data slot as a short, and entity ids pass 32767 on a server that has run a while.
     */
    private final DataSlot yautjaIdLow = DataSlot.standalone();

    private final DataSlot yautjaIdHigh = DataSlot.standalone();

    private final Inventory playerInventory;

    /**
     * Client constructor. No extra data buffer: {@code openMenu(provider, buffer)} is NeoForge-only and fails in
     * {@code :common}. The yautja's id arrives through the {@link #yautjaIdLow}/{@link #yautjaIdHigh} data slots
     * instead.
     */
    public YautjaInventoryMenu(int containerId, Inventory playerInventory) {
        // Sized for every yautja slot (rack, hand, armour): the server syncs one item per slot, and a smaller container
        // overflows on the client when the contents arrive.
        this(containerId, playerInventory, new SimpleContainer(YautjaInventoryContainer.SLOT_COUNT), null);
    }

    public YautjaInventoryMenu(int containerId, Inventory playerInventory, Container container, @Nullable Yautja yautja) {
        super(PredatorMenuTypes.yautjaInventory(), containerId);

        this.container = container;
        this.yautja = yautja;
        this.playerInventory = playerInventory;

        addDataSlot(yautjaIdLow);
        addDataSlot(yautjaIdHigh);

        if (yautja != null) {
            yautjaIdLow.set(yautja.getId() & 0xFFFF);
            yautjaIdHigh.set(yautja.getId() >>> 16);
        }

        container.startOpen(playerInventory.player);

        // The yautja's own rack, in rows of RACK_COLUMNS.
        for (var slot = 0; slot < Yautja.INVENTORY_SIZE; slot++) {
            // YautjaGearSlot, not a plain Slot: it refuses player-only weapons (the hand caster).
            addSlot(
                new YautjaGearSlot(container, slot, RACK_X + slot % RACK_COLUMNS * SLOT_SIZE, RACK_Y + slot / RACK_COLUMNS * SLOT_SIZE)
            );
        }

        // The hand is a whitelist (YautjaHandSlot): yautja weapons only.
        addSlot(new YautjaHandSlot(container, YautjaInventoryContainer.HAND_SLOT, HAND_SLOT_X, HAND_SLOT_Y));

        // The armour it wears, removable. Head to feet, top to bottom, like the player's own inventory.
        addSlot(
            new YautjaArmorSlot(
                container,
                YautjaInventoryContainer.HEAD_SLOT,
                ARMOR_X,
                ARMOR_Y,
                net.minecraft.world.entity.EquipmentSlot.HEAD
            )
        );
        addSlot(
            new YautjaArmorSlot(
                container,
                YautjaInventoryContainer.CHEST_SLOT,
                ARMOR_X,
                ARMOR_Y + SLOT_SIZE,
                net.minecraft.world.entity.EquipmentSlot.CHEST
            )
        );
        addSlot(
            new YautjaArmorSlot(
                container,
                YautjaInventoryContainer.LEGS_SLOT,
                ARMOR_X,
                ARMOR_Y + 2 * SLOT_SIZE,
                net.minecraft.world.entity.EquipmentSlot.LEGS
            )
        );
        addSlot(
            new YautjaArmorSlot(
                container,
                YautjaInventoryContainer.FEET_SLOT,
                ARMOR_X,
                ARMOR_Y + 3 * SLOT_SIZE,
                net.minecraft.world.entity.EquipmentSlot.FEET
            )
        );

        for (var row = 0; row < 3; row++) {
            for (var column = 0; column < 9; column++) {
                addSlot(
                    new Slot(
                        playerInventory,
                        column + row * 9 + 9,
                        PLAYER_INVENTORY_X + column * SLOT_SIZE,
                        PLAYER_INVENTORY_Y + row * SLOT_SIZE
                    )
                );
            }
        }

        for (var column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, PLAYER_INVENTORY_X + column * SLOT_SIZE, PLAYER_HOTBAR_Y));
        }
    }

    public @Nullable Yautja yautja() {
        if (yautja != null) {
            return yautja;
        }

        // The client reads each half back as a signed short, so mask both before joining them.
        var id = (yautjaIdHigh.get() & 0xFFFF) << 16 | yautjaIdLow.get() & 0xFFFF;

        return id != 0 && playerInventory.player.level().getEntity(id) instanceof Yautja found ? found : null;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        var slot = slots.get(index);

        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        var stack = slot.getItem();
        var copy = stack.copy();
        // Every yautja slot (rack, hand, armour) comes before the player's.
        if (index < YAUTJA_SLOTS) {
            // Out of the yautja, into the player.
            if (!moveItemStackTo(stack, YAUTJA_SLOTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Into the yautja: predator armour to its armour slot first, everything else to the rack. Never into the
            // hand:
            // that sets the debug weapon lock, which should be done on purpose.
            var armourFirst = YautjaInventoryContainer.HEAD_SLOT;

            if (
                !moveItemStackTo(stack, armourFirst, YAUTJA_SLOTS, false)
                    && !moveItemStackTo(stack, 0, Yautja.INVENTORY_SIZE, false)
            ) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        return copy;
    }

    /**
     * Forces a weapon re-pick on close: the yautja only re-picks when its target changes, so swapped kit would
     * otherwise sit unused.
     */
    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);
        container.stopOpen(player);

        if (yautja != null && !player.level().isClientSide) {
            yautja.forceWeaponRepick();
        }
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return yautja == null || (yautja.isAlive() && yautja.distanceToSqr(player) <= 64.0D);
    }
}
