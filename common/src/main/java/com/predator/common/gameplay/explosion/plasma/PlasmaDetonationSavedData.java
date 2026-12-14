package com.predator.common.gameplay.explosion.plasma;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Carving progress of every unfinished plasma detonation, per dimension, so one interrupted by a world unload (in
 * single player, logging out) resumes exactly where it stopped. Restarting would re-transform already carved terrain.
 * Only the id, centre, two ints, the opaque cursor array and whether the carve keeps to the world's rules are stored;
 * the caller rebuilds the explosion and its callbacks, then restores the cursors.
 */
public class PlasmaDetonationSavedData extends SavedData {

    /** The doubled prefix is an old copy slip, kept: renaming the file would orphan detonations saved under it. */
    private static final String FILE_ID = "avp_predator_avp_predator_plasma_detonations";

    private static final String NBT_EXPLOSIONS = "Explosions";

    private static final String NBT_ID = "Id";

    private static final String NBT_CENTER_X = "CenterX";

    private static final String NBT_CENTER_Y = "CenterY";

    private static final String NBT_CENTER_Z = "CenterZ";

    private static final String NBT_RADIUS = "Radius";

    private static final String NBT_MAX_KNOCKBACK = "MaxKnockback";

    private static final String NBT_CURSOR_STATE = "CursorState";

    /** Set for a blast a mob armed (a killed Hunter's gauntlet); missing in older saves, which read as false. */
    private static final String NBT_RESPECTS_RULES = "RespectsRules";

    /**
     * Everything needed to rebuild an interrupted explosion and put it back where it stopped.
     *
     * @param cursorState   opaque here; only meaningful to the explosion library
     * @param respectsRules whether the carve keeps to mobGriefing and claims (a blast a mob armed)
     */
    public record PendingExplosion(
        UUID id,
        Vec3 center,
        int radius,
        int maxKnockback,
        int[] cursorState,
        boolean respectsRules
    ) {}

    /**
     * Uses the three-argument {@code SavedData.Factory}: the two-argument form is a NeoForge patch that the common
     * module cannot see. The data-fix type is null (no fixer): NeoForge skips a null type and so does Fabric API.
     */
    public static PlasmaDetonationSavedData get(ServerLevel level) {
        return level.getDataStorage()
            .computeIfAbsent(
                new SavedData.Factory<>(
                    PlasmaDetonationSavedData::new,
                    PlasmaDetonationSavedData::load,
                    null
                ),
                FILE_ID
            );
    }

    public static PlasmaDetonationSavedData load(CompoundTag compoundTag, HolderLookup.Provider registries) {
        var savedData = new PlasmaDetonationSavedData();
        var listTag = compoundTag.getList(NBT_EXPLOSIONS, Tag.TAG_COMPOUND);

        for (var i = 0; i < listTag.size(); i++) {
            var entry = listTag.getCompound(i);

            if (!entry.hasUUID(NBT_ID)) {
                continue;
            }

            var id = entry.getUUID(NBT_ID);
            var center = new Vec3(
                entry.getDouble(NBT_CENTER_X),
                entry.getDouble(NBT_CENTER_Y),
                entry.getDouble(NBT_CENTER_Z)
            );

            savedData.pendingExplosions.put(
                id,
                new PendingExplosion(
                    id,
                    center,
                    entry.getInt(NBT_RADIUS),
                    entry.getInt(NBT_MAX_KNOCKBACK),
                    entry.getIntArray(NBT_CURSOR_STATE),
                    entry.getBoolean(NBT_RESPECTS_RULES)
                )
            );
        }

        return savedData;
    }

    private final Map<UUID, PendingExplosion> pendingExplosions = new LinkedHashMap<>();

    /**
     * Records an explosion's progress, replacing any earlier snapshot. Called once per carving cycle; it only marks the
     * data dirty, so at most one cycle of progress is lost.
     */
    public void record(UUID id, Vec3 center, int radius, int maxKnockback, int[] cursorState, boolean respectsRules) {
        pendingExplosions.put(id, new PendingExplosion(id, center, radius, maxKnockback, cursorState, respectsRules));
        setDirty();
    }

    public void forget(UUID id) {
        if (pendingExplosions.remove(id) != null) {
            setDirty();
        }
    }

    /** A snapshot of what is outstanding, safe to iterate while resuming (which re-records into the map). */
    public List<PendingExplosion> pendingExplosions() {
        return List.copyOf(pendingExplosions.values());
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag compoundTag, @NotNull HolderLookup.Provider registries) {
        var listTag = new ListTag();

        for (var pendingExplosion : pendingExplosions.values()) {
            var entry = new CompoundTag();

            entry.putUUID(NBT_ID, pendingExplosion.id());
            entry.putDouble(NBT_CENTER_X, pendingExplosion.center().x());
            entry.putDouble(NBT_CENTER_Y, pendingExplosion.center().y());
            entry.putDouble(NBT_CENTER_Z, pendingExplosion.center().z());
            entry.putInt(NBT_RADIUS, pendingExplosion.radius());
            entry.putInt(NBT_MAX_KNOCKBACK, pendingExplosion.maxKnockback());
            entry.putIntArray(NBT_CURSOR_STATE, pendingExplosion.cursorState());

            if (pendingExplosion.respectsRules()) {
                entry.putBoolean(NBT_RESPECTS_RULES, true);
            }

            listTag.add(entry);
        }

        compoundTag.put(NBT_EXPLOSIONS, listTag);

        return compoundTag;
    }
}
