package com.predator.client.render.block;

import com.predator.common.gameplay.wright.piece.StonePieces;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Biome water tint for the village's water pieces. Their water faces use vanilla's grey water textures on tint index 0
 * and the translucent layer, so they match real water in every biome. Items use vanilla's default water blue.
 */
public final class WaterPieceColors {

    /** The pieces with water in them. */
    public static final List<String> IDS = List.of(
        "village_fountain",
        "fountain_spout",
        "village_well",
        "wash_basin",
        "purification_basin",
        "quench_trough",
        "water_trough",
        "water_channel",
        "water_jar"
    );

    /** Vanilla's water colour where no biome is known (items, the creative menu). */
    public static final int DEFAULT_WATER = 0xFF3F76E4;

    private WaterPieceColors() {
        throw new UnsupportedOperationException();
    }

    /**
     * The water pieces' blocks.
     *
     * @return one block per id
     */
    public static Block[] blocks() {
        return IDS.stream().map(StonePieces::byId).toArray(Block[]::new);
    }

    /**
     * The block colour: biome water on tint index 0, untouched elsewhere.
     *
     * @param state     the block state
     * @param level     the level, if known
     * @param pos       the position, if known
     * @param tintIndex the face's tint index
     * @return the colour, or -1 for no tint
     */
    public static int color(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int tintIndex) {
        if (tintIndex != 0) {
            return -1;
        }

        return level != null && pos != null ? BiomeColors.getAverageWaterColor(level, pos) : DEFAULT_WATER;
    }
}
