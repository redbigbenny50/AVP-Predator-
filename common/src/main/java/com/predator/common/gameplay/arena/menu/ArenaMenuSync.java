package com.predator.common.gameplay.arena.menu;

import com.predator.Predator;
import com.predator.common.gameplay.arena.ArenaAltarBlockEntity;
import com.predator.common.gameplay.arena.ArenaOpponents;
import com.predator.common.network.packet.S2CArenaMenuPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Nov 8 - sends an arena screen its lists, and takes the loadout name back. */
public final class ArenaMenuSync {

    private ArenaMenuSync() {}

    static void sendAltar(ServerPlayer player, ArenaAltarMenu menu, List<ArenaOpponents.Group> groups) {
        var mods = new ArrayList<String>();
        var mobs = new ArrayList<String>();

        for (int g = 0; g < groups.size(); g++) {
            mods.add(ArenaOpponents.label(groups.get(g).namespace()));

            for (var option : groups.get(g).options()) {
                mobs.add(g + "|" + option.id() + "|" + (option.available() ? 1 : 0));
            }
        }

        send(player, menu, mods, mobs, ArenaMenus.altar(player.level(), menu.center()));
    }

    static void sendLoadouts(ServerPlayer player, ArenaLoadoutMenu menu, @Nullable ArenaAltarBlockEntity altar) {
        send(player, menu, List.of(), List.of(), altar);
    }

    private static void send(
        ServerPlayer player,
        AbstractContainerMenu menu,
        List<String> mods,
        List<String> mobs,
        @Nullable ArenaAltarBlockEntity altar
    ) {
        var loadouts = new ArrayList<String>();

        if (altar != null) {
            for (var loadout : altar.loadouts()) {
                loadouts.add(loadout.name());
            }
        }

        Predator.MOD.networking().sendToClient(player, new S2CArenaMenuPayload(menu.containerId, mods, mobs, loadouts));
    }

    /** Server side of the NAME field. */
    public static void onName(ServerPlayer player, int containerId, String name) {
        if (player.containerMenu instanceof ArenaLoadoutMenu menu && menu.containerId == containerId) {
            menu.rename(name);
        }
    }
}
