package com.predator.common.gameplay.arena;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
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
 * Nov 8 - the completed arenas of one dimension, saved with it.
 * <p>
 * Lookups are a short list walk with a bounding-box test first (an arena is at most 64 across and a world has a few):
 * cheap enough for the block-break, explosion and worshipper checks that call it.
 */
public final class ArenaManager extends SavedData {

    private static final String FILE_ID = "avp_predator_arenas";

    private final Map<UUID, Arena> arenas = new LinkedHashMap<>();

    public static @Nullable ArenaManager get(Level level) {
        if (!(level instanceof ServerLevel server)) {
            return null;
        }

        // ⚠ A real data fixer, never null: vanilla calls it unchecked when the file is read back (see Bounties).
        return server.getDataStorage()
            .computeIfAbsent(
                new SavedData.Factory<>(ArenaManager::new, ArenaManager::load, DataFixTypes.SAVED_DATA_RANDOM_SEQUENCES),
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
     * Whether {@code pos} must not change right now: it is inside an arena whose fight is running, or it is the altar
     * or a totem of one. [stated] "The altar and totems as well as the area inside its boundaries cannot be broken
     * while an arena fight is in process" - "blocks inside above and below the arena cannot be destroyed during the
     * fight".
     */
    public static boolean locked(Level level, BlockPos pos) {
        // ⚠ Called for every block an explosion touches and every block a player breaks or uses: with no fight running
        // anywhere it must cost nothing.
        if (!ArenaFights.anyFight()) {
            return false;
        }

        var manager = get(level);

        if (manager == null) {
            return false;
        }

        for (var arena : manager.arenas.values()) {
            if (arena.fighting() && (arena.contains(pos) || arena.isPart(pos))) {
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
