package com.predator.client.screen.arena;

import com.predator.common.network.packet.S2CArenaMenuPayload;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Nov 8 - the lists the open arena screen shows, as the server last sent them. Client only. */
public final class ArenaClientData {

    /** One mob row: its group, its id ("mixed" or an entity id), whether it fits this arena, and its shown name. */
    public record Mob(
        int group,
        String id,
        boolean available,
        String name
    ) {}

    private static int containerId = -1;

    private static List<String> mods = List.of();

    private static List<Mob> mobs = List.of();

    private static List<String> loadouts = List.of();

    private ArenaClientData() {}

    public static void accept(S2CArenaMenuPayload payload) {
        containerId = payload.containerId();
        mods = List.copyOf(payload.mods());
        loadouts = List.copyOf(payload.loadouts());
        var list = new ArrayList<Mob>();

        for (var entry : payload.mobs()) {
            var parts = entry.split("\\|");

            if (parts.length == 3) {
                list.add(new Mob(Integer.parseInt(parts[0]), parts[1], "1".equals(parts[2]), nameOf(parts[1])));
            }
        }

        mobs = List.copyOf(list);
    }

    private static String nameOf(String id) {
        if ("mixed".equals(id)) {
            return "MIXED";
        }

        var location = ResourceLocation.tryParse(id);
        var type = location == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(location).orElse(null);
        return (type == null ? id : type.getDescription().getString()).toUpperCase(Locale.ROOT);
    }

    public static boolean isFor(int id) {
        return containerId == id;
    }

    public static List<String> mods() {
        return mods;
    }

    public static List<String> loadouts() {
        return loadouts;
    }

    /** The mobs of one group, in the server's order (MIXED first). */
    public static List<Mob> mobs(int group) {
        var list = new ArrayList<Mob>();

        for (var mob : mobs) {
            if (mob.group() == group) {
                list.add(mob);
            }
        }

        return list;
    }

    public static @Nullable String loadout(int index) {
        return index >= 0 && index < loadouts.size() ? loadouts.get(index) : null;
    }
}
