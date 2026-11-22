package com.predator.common.gameplay.arena;

import net.minecraft.world.entity.player.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Nov 8 - who is fighting in an arena right now. The fight engine (phase C) fills it; everything that must behave
 * differently for a fighter (the storage command, containers, death, arena items) asks here.
 */
public final class ArenaFightState {

    private static final Set<UUID> FIGHTING = ConcurrentHashMap.newKeySet();

    private ArenaFightState() {}

    public static boolean isFighting(Player player) {
        return FIGHTING.contains(player.getUUID());
    }

    static void add(UUID player) {
        FIGHTING.add(player);
    }

    static void remove(UUID player) {
        FIGHTING.remove(player);
    }

    /** The server stopped: nobody is fighting in the next one until the engine says so. */
    public static void clear() {
        FIGHTING.clear();
    }
}
