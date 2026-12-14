package com.predator.common.gameplay.arena;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The completed arenas of one dimension, saved with it. Lookups walk a short list with a bounding-box test first (an
 * arena is at most 64 across), cheap enough for the block-break, explosion and worshipper checks.
 */
public final class ArenaManager extends SavedData {

    private static final String FILE_ID = "avp_predator_arenas";

    private final Map<UUID, Arena> arenas = new LinkedHashMap<>();

    public static @Nullable ArenaManager get(Level level) {
        if (!(level instanceof ServerLevel server)) {
            return null;
        }

        // No data fixer: every vanilla one belongs to some other kind of save. Null is handled on both loaders.
        return server.getDataStorage()
            .computeIfAbsent(
                new SavedData.Factory<>(ArenaManager::new, ArenaManager::load, null),
                FILE_ID
            );
    }

    public Collection<Arena> all() {
        return arenas.values();
    }

    public void add(Arena arena) {
        arenas.put(arena.id(), arena);
        setDirty();
    }

    public void remove(Arena arena) {
        arenas.remove(arena.id());
        setDirty();
    }

    public @Nullable Arena byId(@Nullable UUID id) {
        return id == null ? null : arenas.get(id);
    }

    /** {@return the arena whose border contains {@code pos}, or null} */
    public @Nullable Arena at(BlockPos pos) {
        for (var arena : arenas.values()) {
            if (arena.contains(pos)) {
                return arena;
            }
        }

        return null;
    }

    /** {@return the arena this altar or totem belongs to, or null} */
    public @Nullable Arena owning(BlockPos pos) {
        for (var arena : arenas.values()) {
            if (arena.isPart(pos)) {
                return arena;
            }
        }

        return null;
    }

    /**
     * Whether {@code pos} must not change right now: it is inside (or above or below) an arena whose fight is running,
     * or it is the altar or a totem of one.
     */
    public static boolean locked(Level level, BlockPos pos) {
        return locked(level, pos, true);
    }

    /**
     * The player version: a player may break and build again as soon as the fight ends. The settle window after a fight
     * only holds back leftover acid, fire and explosions.
     */
    public static boolean lockedForPlayer(Level level, BlockPos pos) {
        return locked(level, pos, false);
    }

    private static boolean locked(Level level, BlockPos pos, boolean includeSettle) {
        // Called for every block an explosion touches and every block broken or used, so with no fight it must cost
        // nothing.
        if (!ArenaFights.anyFight()) {
            return false;
        }

        var manager = get(level);

        if (manager == null) {
            return false;
        }

        ArenaFights.expireSettling(level);
        var now = level.getGameTime();

        for (var arena : manager.arenas.values()) {
            if ((includeSettle ? arena.lockedAt(now) : arena.fighting()) && (arena.containsOrBorders(pos) || arena.isPart(pos))) {
                return true;
            }
        }

        return false;
    }

    public void changed() {
        setDirty();
    }

    public static ArenaManager load(CompoundTag tag, HolderLookup.Provider registries) {
        var manager = new ArenaManager();

        for (var entry : tag.getList("arenas", Tag.TAG_COMPOUND)) {
            var arena = Arena.load((CompoundTag) entry);
            manager.arenas.put(arena.id(), arena);
        }

        return manager;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        var list = new ListTag();
        new ArrayList<>(arenas.values()).forEach(arena -> list.add(arena.save()));
        tag.put("arenas", list);
        return tag;
    }
}
