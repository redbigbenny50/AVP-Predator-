package com.predator.common.gameplay.arena.menu;

import com.predator.common.gameplay.arena.ArenaAltarBlockEntity;
import com.predator.common.gameplay.arena.ArenaItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.function.Predicate;

/** Nov 8 - opening the three arena screens, and the ghost-slot click rules they share. */
public final class ArenaMenus {

    /** Player inventory, as the approved mocks place it (shared by all three screens). */
    public static final int INVENTORY_X = 80;

    public static final int INVENTORY_Y = 166;

    public static final int HOTBAR_Y = 224;

    private ArenaMenus() {}

    public static void openAltar(ServerPlayer player, BlockPos center) {
        player.openMenu(
            new SimpleMenuProvider(
                (id, inventory, who) -> new ArenaAltarMenu(id, inventory, center),
                Component.translatable("container.avp_predator.arena_altar")
            )
        );
    }

    public static void openLoadouts(ServerPlayer player, BlockPos center) {
        player.openMenu(
            new SimpleMenuProvider(
                (id, inventory, who) -> new ArenaLoadoutMenu(id, inventory, center),
                Component.translatable("container.avp_predator.arena_loadout")
            )
        );
    }

    public static void openRewards(ServerPlayer player, BlockPos center) {
        player.openMenu(
            new SimpleMenuProvider(
                (id, inventory, who) -> new ArenaRewardsMenu(id, inventory, center),
                Component.translatable("container.avp_predator.arena_rewards")
            )
        );
    }

    public static void addInventory(AbstractContainerMenu menu, Inventory inventory, java.util.function.Consumer<Slot> add) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                add.accept(new Slot(inventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }

        for (int col = 0; col < 9; col++) {
            add.accept(new Slot(inventory, col, INVENTORY_X + col * 18, HOTBAR_Y));
        }
    }

    public static @org.jetbrains.annotations.Nullable ArenaAltarBlockEntity altar(Level level, BlockPos center) {
        return level.isLoaded(center) && level.getBlockEntity(center) instanceof ArenaAltarBlockEntity altar ? altar : null;
    }

    /**
     * A click on a ghost slot: the cursor's item (left click: the whole stack's count; right click: one) is recorded as
     * a copy, an empty cursor clears it. The cursor is never changed. Refused items say why. {@return true when the
     * click was a ghost click and has been handled}
     */
    public static boolean ghostClick(
        AbstractContainerMenu menu,
        Slot slot,
        int button,
        ClickType type,
        Player player,
        Predicate<ItemStack> allowed,
        java.util.function.BiConsumer<Integer, ItemStack> set
    ) {
        if (!(slot instanceof GhostSlot)) {
            return false;
        }

        if (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE) {
            var carried = menu.getCarried();

            if (carried.isEmpty()) {
                set.accept(slot.getContainerSlot(), ItemStack.EMPTY);
            } else if (allowed.test(carried)) {
                var copy = carried.copyWithCount(button == 1 ? 1 : carried.getCount());
                set.accept(slot.getContainerSlot(), copy);
            } else {
                refused(player);
            }
        }

        return true;
    }

    public static void refusedEdit(Player player) {
        player.displayClientMessage(Component.translatable("message.avp_predator.arena.not_owner").withStyle(ChatFormatting.RED), true);
    }

    public static void refused(Player player) {
        player.displayClientMessage(Component.translatable("message.avp_predator.arena.not_allowed").withStyle(ChatFormatting.RED), true);
    }

    /** Shift-click from the inventory: the stack's copy goes to the first empty ghost slot in [from, to). */
    public static void ghostQuickMove(
        ItemStack stack,
        Predicate<ItemStack> allowed,
        Player player,
        int from,
        int to,
        java.util.function.IntPredicate empty,
        java.util.function.BiConsumer<Integer, ItemStack> set
    ) {
        if (stack.isEmpty()) {
            return;
        }

        if (!allowed.test(stack)) {
            refused(player);
            return;
        }

        for (int i = from; i < to; i++) {
            if (empty.test(i)) {
                set.accept(i, stack.copy());
                return;
            }
        }
    }

    /** Within reach of the altar, and the altar still there. */
    public static boolean nearAltar(Player player, BlockPos center) {
        return player.distanceToSqr(center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D) <= 64.0D
            && altar(player.level(), center) != null;
    }

    static boolean allowedInLoadout(ItemStack stack) {
        return ArenaItems.allowedInLoadout(stack);
    }

    static boolean allowedAsReward(ItemStack stack) {
        return ArenaItems.allowedAsReward(stack);
    }
}
