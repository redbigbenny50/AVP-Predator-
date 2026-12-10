package com.predator.common.gameplay.menu;

import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehaviors;
import com.predator.common.gameplay.item.GauntletItem;
import com.predator.common.registry.init.PredatorMenuTypes;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorItems;
import com.predator.common.registry.tag.PredatorItemTags;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * The gauntlet container: five ammunition slots, one cloak housing and the player's inventory. Coordinates come from
 * the GUI texture (ammunition at x=8, 18px pitch, y=16; cloak at 135,45), kept here so the screen cannot drift.
 */
public class GauntletMenu extends AbstractContainerMenu {

    public static final int AMMO_X = 11;

    public static final int AMMO_Y = 17;

    public static final int SLOT_PITCH = 18;

    public static final int CLOAK_X = 136;

    public static final int CLOAK_Y = 36;

    private static final int INVENTORY_X = 9;

    private static final int INVENTORY_Y = 85;

    private static final int HOTBAR_Y = 143;

    private final GauntletContents contents;

    private final ItemStack gauntlet;

    private final InteractionHand hand;

    /** The live stack this menu is bound to (the offhand gauntlet for the worn GUI). */
    public ItemStack getGauntlet() {
        return gauntlet;
    }

    /**
     * Client constructor. Binds to the real offhand stack, not {@code ItemStack.EMPTY}: EMPTY is a shared singleton
     * that discards component writes, so synced slots would render empty. Falls back to EMPTY only if nothing is worn.
     */
    public GauntletMenu(int id, Inventory inventory) {
        this(id, inventory, GauntletItem.equipped(inventory.player), InteractionHand.OFF_HAND);
    }

    public GauntletMenu(int id, Inventory inventory, ItemStack gauntlet, InteractionHand hand) {
        super(PredatorMenuTypes.gauntlet(), id);

        this.gauntlet = gauntlet;
        this.hand = hand;
        this.contents = new GauntletContents(gauntlet);

        for (var index = 0; index < GauntletContents.AMMO_SLOTS; index++) {
            addSlot(
                new Slot(contents, index, AMMO_X + index * SLOT_PITCH, AMMO_Y) {

                    /** Only gauntlet ammunition: a tag, so a pack can add its own. */
                    @Override
                    public boolean mayPlace(@NotNull ItemStack stack) {
                        return stack.is(PredatorItemTags.GAUNTLET_AMMUNITION);
                    }
                }
            );
        }

        addSlot(
            new Slot(contents, GauntletContents.CLOAK_SLOT, CLOAK_X, CLOAK_Y) {

                @Override
                public boolean mayPlace(@NotNull ItemStack stack) {
                    return stack.is(PredatorItemTags.CLOAK_CORES);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            }
        );

        for (var row = 0; row < 3; row++) {
            for (var column = 0; column < 9; column++) {
                addSlot(
                    new Slot(
                        inventory,
                        column + row * 9 + 9,
                        INVENTORY_X + column * SLOT_PITCH,
                        INVENTORY_Y + row * SLOT_PITCH
                    )
                );
            }
        }

        for (var column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * SLOT_PITCH, HOTBAR_Y));
        }
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        var slot = slots.get(index);

        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        // A copy: getItem parses fresh each call, and moveItemStackTo mutates what it is given, so the result must be
        // written back explicitly (setChanged() is a no-op here).
        var moving = slot.getItem().copy();
        var original = moving.copy();

        if (index < GauntletContents.SIZE) {
            if (!moveItemStackTo(moving, GauntletContents.SIZE, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveIntoGauntlet(moving)) {
            return ItemStack.EMPTY;
        }

        // Write the remainder back whether it emptied or not, or a half-moved stack would be duplicated.
        slot.set(moving.isEmpty() ? ItemStack.EMPTY : moving);

        // Vanilla's contract: source-slot side effects fire on a shift-click too.
        slot.onTake(player, moving);

        return original;
    }

    /**
     * Shift-click into the gauntlet. Vanilla's moveItemStackTo merges by growing the slot's stack in place, but a
     * gauntlet slot hands out a fresh copy each time and saves nothing on setChanged, so merged rounds vanished while
     * the player's stack still shrank. Every change here goes through {@code slot.set}. {@return whether anything
     * moved}
     */
    private boolean moveIntoGauntlet(ItemStack moving) {
        var moved = false;

        // Topping up stacks of the same ammo first, then empty slots, as vanilla does.
        for (var index = 0; index < GauntletContents.SIZE && !moving.isEmpty(); index++) {
            var slot = slots.get(index);
            var existing = slot.getItem();

            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, moving) || !slot.mayPlace(moving)) {
                continue;
            }

            var room = Math.min(slot.getMaxStackSize(existing), existing.getMaxStackSize()) - existing.getCount();

            if (room <= 0) {
                continue;
            }

            var added = Math.min(room, moving.getCount());
            slot.set(existing.copyWithCount(existing.getCount() + added));
            moving.shrink(added);
            moved = true;
        }

        for (var index = 0; index < GauntletContents.SIZE && !moving.isEmpty(); index++) {
            var slot = slots.get(index);

            if (slot.hasItem() || !slot.mayPlace(moving)) {
                continue;
            }

            var placed = Math.min(moving.getCount(), slot.getMaxStackSize(moving));
            slot.set(moving.split(placed));
            moved = true;
        }

        return moved;
    }

    /**
     * Closes if the gauntlet leaves the offhand or stops being a gauntlet. Identity alone is not enough: a stack
     * replaced in place would get its contents resurrected.
     */
    @Override
    public boolean stillValid(@NotNull Player player) {
        var held = player.getItemInHand(hand);

        return held == gauntlet && held.is(PredatorItems.GAUNTLET.get());
    }

    /**
     * Sends the close clip from the server so everyone sees the wrist door shut, for the worn gauntlet only.
     * {@code removed} runs on both sides; only the server sends.
     */
    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);

        if (!player.level().isClientSide && hand == InteractionHand.OFF_HAND && GauntletItem.isEquipped(player, gauntlet)) {
            GauntletItem.syncClip(player, "close", AzPlayBehaviors.PLAY_ONCE);
            player.level()
                .playSound(null, player.blockPosition(), PredatorSoundEvents.GAUNTLET_CLOSE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }
}
