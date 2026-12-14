package com.predator.common.gameplay.gauntlet.destruct;

import com.predator.common.gameplay.explosion.plasma.PlasmaDetonation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Every armed gauntlet in the world, by id, with its deadline and last known position. The countdown is a deadline on
 * the stack; holders only refresh "last seen here". If nothing sees it (a chest, an unloaded chunk, a logged-out
 * player), this detonates it at its last known position, so getting rid of it never stops the countdown. Saved in the
 * overworld's data.
 */
public class GauntletDestructRegistry extends SavedData {

    private static final String NAME = "avp_predator_gauntlet_destruct";

    // No data fixer: the mod has no fixes of its own, and NeoForge (and Fabric API) skip a null type. A vanilla
    // type would run that type's fixes over this file.
    private static final SavedData.Factory<GauntletDestructRegistry> FACTORY = new SavedData.Factory<>(
        GauntletDestructRegistry::new,
        GauntletDestructRegistry::load,
        null
    );

    private final Map<UUID, Entry> entries = new LinkedHashMap<>();

    /**
     * Countdowns defused by turning the rule off. Gauntlets nobody held at the time (chests, unloaded chunks, offline
     * players) still carry their countdown; when one is seen again it is cleared, not treated as already blown.
     */
    private final Set<UUID> defused = new HashSet<>();

    /** Whether this world has had the single-player {@code prednuke} default applied. See PredatorGameRules. */
    private boolean prednukeDefaulted;

    public record Entry(
        ResourceKey<Level> dimension,
        Vec3 lastPos,
        long deadline,
        @Nullable UUID armer
    ) {}

    public static GauntletDestructRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public void register(UUID id, ResourceKey<Level> dimension, Vec3 pos, long deadline, @Nullable UUID armer) {
        entries.put(id, new Entry(dimension, pos, deadline, armer));
        setDirty();
    }

    /** Refreshes the last known position. Cheap: called every tick by whatever holds the gauntlet. */
    public void touch(UUID id, ResourceKey<Level> dimension, Vec3 pos) {
        var entry = entries.get(id);

        if (entry != null && (entry.dimension() != dimension || entry.lastPos().distanceToSqr(pos) > 0.01)) {
            entries.put(id, new Entry(dimension, pos, entry.deadline(), entry.armer()));
            setDirty();
        }
    }

    public @Nullable Entry remove(UUID id) {
        var removed = entries.remove(id);

        if (removed != null) {
            setDirty();
        }

        return removed;
    }

    public boolean contains(UUID id) {
        return entries.containsKey(id);
    }

    /** {@return true the first time this is called for the world}, and records that it was. */
    public boolean markPrednukeDefaulted() {
        if (prednukeDefaulted) {
            return false;
        }

        prednukeDefaulted = true;
        setDirty();

        return true;
    }

    /** Rule turned off with countdowns running: every one of them is defused, nothing goes off. */
    public void defuseAll() {
        if (!entries.isEmpty()) {
            defused.addAll(entries.keySet());
            entries.clear();
            setDirty();
        }
    }

    /** {@return true, once, if this countdown was defused by the rule going off} The id is forgotten afterwards. */
    public boolean takeDefused(UUID id) {
        if (defused.remove(id)) {
            setDirty();
            return true;
        }

        return false;
    }

    /**
     * The backstop: anything past its deadline that no holder detonated this tick goes off at its last known position,
     * loading the chunk if needed.
     */
    public static void tickLevel(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        var registry = get(serverLevel.getServer());

        if (registry.entries.isEmpty()) {
            return;
        }

        if (!com.predator.common.registry.init.PredatorGameRules.isSelfDestructEnabled(serverLevel)) {
            registry.defuseAll();
            return;
        }

        var now = serverLevel.getGameTime();
        var due = new ArrayList<Map.Entry<UUID, Entry>>();

        for (var entry : registry.entries.entrySet()) {
            if (entry.getValue().dimension() == serverLevel.dimension() && now >= entry.getValue().deadline()) {
                due.add(entry);
            }
        }

        for (var entry : due) {
            registry.remove(entry.getKey());

            var pos = entry.getValue().lastPos();

            serverLevel.getChunk(BlockPos.containing(pos));
            PlasmaDetonation.detonate(serverLevel, pos, entry.getValue().armer());
        }
    }

    private static GauntletDestructRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        var registry = new GauntletDestructRegistry();

        registry.prednukeDefaulted = tag.getBoolean("PrednukeDefaulted");

        for (var element : tag.getList("Entries", Tag.TAG_COMPOUND)) {
            var compound = (CompoundTag) element;
            var dimension = ResourceKey.create(
                net.minecraft.core.registries.Registries.DIMENSION,
                ResourceLocation.parse(compound.getString("Dimension"))
            );
            var pos = new Vec3(compound.getDouble("X"), compound.getDouble("Y"), compound.getDouble("Z"));
            var armer = compound.hasUUID("Armer") ? compound.getUUID("Armer") : null;

            registry.entries.put(compound.getUUID("Id"), new Entry(dimension, pos, compound.getLong("Deadline"), armer));
        }

        for (var element : tag.getList("Defused", Tag.TAG_INT_ARRAY)) {
            registry.defused.add(net.minecraft.nbt.NbtUtils.loadUUID(element));
        }

        return registry;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        var list = new ListTag();

        for (var entry : entries.entrySet()) {
            var compound = new CompoundTag();

            compound.putUUID("Id", entry.getKey());
            compound.putString("Dimension", entry.getValue().dimension().location().toString());
            compound.putDouble("X", entry.getValue().lastPos().x);
            compound.putDouble("Y", entry.getValue().lastPos().y);
            compound.putDouble("Z", entry.getValue().lastPos().z);
            compound.putLong("Deadline", entry.getValue().deadline());

            if (entry.getValue().armer() != null) {
                compound.putUUID("Armer", entry.getValue().armer());
            }

            list.add(compound);
        }

        tag.put("Entries", list);

        var defusedList = new ListTag();

        for (var id : defused) {
            defusedList.add(net.minecraft.nbt.NbtUtils.createUUID(id));
        }

        tag.put("Defused", defusedList);
        tag.putBoolean("PrednukeDefaulted", prednukeDefaulted);

        return tag;
    }
}
