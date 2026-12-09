package com.predator.common.gameplay.arena;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;

/**
 * The arena's "no storage while fighting" rule, shared by both loaders: the vanilla openMenu hook
 * (MixinServerPlayer_ArenaContainers) and NeoForge's PlayerContainerEvent.Open listener both call {@link #check}. An
 * item-storage container a fighter opens is closed again at once, so arena-only gear cannot outlive the fight; other
 * screens are left alone. Calling it twice is safe.
 */
public final class ArenaContainers {

    private ArenaContainers() {}

    public static void check(ServerPlayer player) {
        if (!ArenaFightState.isFighting(player)) {
            return;
        }

        var menu = player.containerMenu;

        if (
            menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu || menu instanceof HopperMenu || menu instanceof DispenserMenu
                || menu instanceof AbstractFurnaceMenu || menu instanceof BrewingStandMenu || menu instanceof CrafterMenu
                || isModdedStorage(player, menu)
        ) {
            player.closeContainer();
            tell(player);
        }
    }

    /**
     * A screen from another mod with slots that are not the player's own inventory: backpacks, storage blocks, AE2 or
     * RS terminals, Create vaults. Vanilla's own work screens (anvil, crafting table, grindstone...) hand their items
     * back on close, so only slots or containers from outside the game itself count. This mod's own screens (the
     * arena's, the gauntlet's) were allowed before and still are.
     */
    private static boolean isModdedStorage(ServerPlayer player, net.minecraft.world.inventory.AbstractContainerMenu menu) {
        if (menu == player.inventoryMenu || menu.getClass().getName().startsWith("com.predator.")) {
            return false;
        }

        for (var slot : menu.slots) {
            if (slot.container == player.getInventory()) {
                continue;
            }

            if (
                !slot.getClass().getName().startsWith("net.minecraft.") || !slot.container.getClass().getName().startsWith("net.minecraft.")
            ) {
                return true;
            }
        }

        return false;
    }

    public static void tell(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.avp_predator.arena.no_containers").withStyle(ChatFormatting.RED), true);
    }
}
