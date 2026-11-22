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
 * Nov 8 - the arena's "no storage while fighting" rule, shared by both loaders: the vanilla openMenu hook
 * (MixinServerPlayer_ArenaContainers) and NeoForge's PlayerContainerEvent.Open listener both call {@link #check}.
 * <p>
 * A fighter cannot put arena-only gear away anywhere it would outlive the fight: an item-storage container (chests,
 * barrels, ender chests, shulker boxes, hoppers, droppers, dispensers, furnaces, brewing stands, crafters) is closed
 * again the moment it opens. Other screens (the gauntlet, a crafting table) are left alone. Calling it twice is safe:
 * once closed, the open menu is the player's own inventory, which never matches.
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
        ) {
            player.closeContainer();
            tell(player);
        }
    }

    public static void tell(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.avp_predator.arena.no_containers").withStyle(ChatFormatting.RED), true);
    }
}
