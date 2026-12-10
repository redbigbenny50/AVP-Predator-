package com.predator.common.gameplay.hunt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * The freeze grenade's ice patch: the ground's top surface turns to packed ice (plain ice melts into water), water
 * freezes over, and anything standing in it keeps freezing; at 10% health, or any passive mob, it freezes solid
 * (FreezeBridge). The original blocks are saved with the world per dimension and restored when their chunk is loaded,
 * only if still the ice they became, so a server stop or unload mid-patch loses nothing.
 */
public final class FreezePatches extends SavedData {

    private static final String FILE_ID = "avp_predator_freeze_patches";

    private record Thaw(
        BlockPos pos,
        BlockState original,
        long at
    ) {}

    private record Patch(
        BlockPos centre,
        int radius,
        long until
    ) {}

    private final List<Thaw> thaws = new ArrayList<>();

    private final List<Patch> patches = new ArrayList<>();

    public static FreezePatches get(ServerLevel level) {
        return level.getDataStorage()
            .computeIfAbsent(
                new SavedData.Factory<>(FreezePatches::new, FreezePatches::load, null),
                FILE_ID
            );
    }

    /** Lays a patch of ice around the blast. */
    public static void freeze(ServerLevel level, BlockPos centre, int radius, int ticks) {
        var data = get(level);
        var until = level.getGameTime() + ticks;
        var ice = Blocks.PACKED_ICE.defaultBlockState();

        for (var dx = -radius; dx <= radius; dx++) {
            for (var dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }

                for (var dy = 2; dy >= -3; dy--) {
                    var pos = centre.offset(dx, dy, dz);
                    var state = level.getBlockState(pos);

                    if (state.isAir() || state.is(Blocks.PACKED_ICE)) {
                        continue;
                    }

                    var water = state.is(Blocks.WATER) && state.getFluidState().isSource();
                    var surface = state.isCollisionShapeFullBlock(level, pos) && !state.hasBlockEntity()
                        && state.getDestroySpeed(level, pos) >= 0.0F && level.getBlockState(pos.above()).isAir()
                        && !isValuable(state);

                    if (water || surface) {
                        data.thaws.add(new Thaw(pos.immutable(), state, until));
                        level.setBlockAndUpdate(pos, ice);
                    }

                    // Only the top block of each column. A surface with a plant on it is skipped: icing it would pop
                    // the plant off.
                    break;
                }
            }
        }

        data.patches.add(new Patch(centre.immutable(), radius, until));
        data.setDirty();
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> ORES = net.minecraft.tags.TagKey.create(
        net.minecraft.core.registries.Registries.BLOCK,
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "ores")
    );

    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> STORAGE_BLOCKS = net.minecraft.tags.TagKey.create(
        net.minecraft.core.registries.Registries.BLOCK,
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "storage_blocks")
    );

    /**
     * Ores and metal or gem blocks are never iced. The ice only thaws back if it is still there, so breaking it first
     * would lose a diamond block for good.
     */
    private static boolean isValuable(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(ORES) || state.is(STORAGE_BLOCKS) || state.is(net.minecraft.tags.BlockTags.BEACON_BASE_BLOCKS);
    }

    /** Registered on post-level-tick. */
    public static void tickLevel(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        var data = get(serverLevel);

        if (data.thaws.isEmpty() && data.patches.isEmpty()) {
            return;
        }

        var now = serverLevel.getGameTime();
        var changed = data.thaws.removeIf(thaw -> {
            if (now < thaw.at() || !serverLevel.isLoaded(thaw.pos())) {
                return false;
            }

            if (serverLevel.getBlockState(thaw.pos()).is(Blocks.PACKED_ICE)) {
                serverLevel.setBlockAndUpdate(thaw.pos(), thaw.original());
            }

            return true;
        });

        changed |= data.patches.removeIf(patch -> now >= patch.until());

        for (var patch : data.patches) {
            if (!serverLevel.isLoaded(patch.centre())) {
                continue;
            }

            if (now % 5 == 0) {
                serverLevel.sendParticles(
                    ParticleTypes.SNOWFLAKE,
                    patch.centre().getX() + 0.5,
                    patch.centre().getY() + 1.0,
                    patch.centre().getZ() + 0.5,
                    12,
                    patch.radius() * 0.6,
                    0.6,
                    patch.radius() * 0.6,
                    0.01
                );
            }

            var box = new AABB(patch.centre()).inflate(patch.radius(), 2.0, patch.radius());

            for (var living : serverLevel.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::canFreeze)) {
                // Held at fully frozen while it stands in the patch; vanilla thaws it off again once it leaves.
                living.setTicksFrozen(Math.max(living.getTicksFrozen(), living.getTicksRequiredToFreeze() + 20));

                // Freezing solid: worn down to 10% by the chill, or any passive mob.
                if (now % 10 == 0) {
                    com.predator.common.gameplay.freeze.FreezeBridge.tryFreezeSolid(living);
                }
            }
        }

        if (changed) {
            data.setDirty();
        }
    }

    public static FreezePatches load(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new FreezePatches();
        var blocks = registries.lookupOrThrow(Registries.BLOCK);

        for (var entry : tag.getList("thaws", Tag.TAG_COMPOUND)) {
            var compound = (CompoundTag) entry;
            var state = NbtUtils.readBlockState(blocks, compound.getCompound("state"));
            var savedName = compound.getCompound("state").getString("Name");

            // A frozen block whose mod is gone reads as air. Thawing it to air would delete it, so it stays packed ice.
            if (state.isAir() && !savedName.isEmpty() && !savedName.equals("minecraft:air")) {
                continue;
            }

            data.thaws.add(new Thaw(BlockPos.of(compound.getLong("pos")), state, compound.getLong("at")));
        }

        for (var entry : tag.getList("patches", Tag.TAG_COMPOUND)) {
            var compound = (CompoundTag) entry;
            data.patches.add(new Patch(BlockPos.of(compound.getLong("centre")), compound.getInt("radius"), compound.getLong("until")));
        }

        return data;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        var thawList = new ListTag();

        for (var thaw : thaws) {
            var compound = new CompoundTag();
            compound.putLong("pos", thaw.pos().asLong());
            compound.put("state", NbtUtils.writeBlockState(thaw.original()));
            compound.putLong("at", thaw.at());
            thawList.add(compound);
        }

        var patchList = new ListTag();

        for (var patch : patches) {
            var compound = new CompoundTag();
            compound.putLong("centre", patch.centre().asLong());
            compound.putInt("radius", patch.radius());
            compound.putLong("until", patch.until());
            patchList.add(compound);
        }

        tag.put("thaws", thawList);
        tag.put("patches", patchList);

        return tag;
    }
}
