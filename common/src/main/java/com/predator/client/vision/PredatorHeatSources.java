package com.predator.client.vision;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a block is worth as a heat source, on the thermal shader's gradient scale: 0 ambient, 0.5 mid, 1.0 the top.
 * Authored per block, not derived from light (a sea lantern is bright and cold); anything absent contributes nothing.
 * Blocks with a {@code lit} property (furnace, blast furnace, smoker, campfire, candle) only count while lit.
 */
public final class PredatorHeatSources {

    // Ratings follow consequence, not brightness: what will hurt you. A torch or furnace reads warm, not dangerous.
    // The scale is a position on the thermal gradient: 0.25 blue, 0.5 green, 0.75 yellow, 1.0 red.

    /** Sets you on fire. Red: a warning, not a temperature. */
    private static final float HEAT_IGNITES = 1.0F;

    /** Damages on contact but will not set you alight. Red-orange. */
    private static final float HEAT_BURNS = 0.85F;

    /** Obviously, unmistakably hot, and harmless to stand next to. Yellow. */
    private static final float HEAT_HOT = 0.75F;

    private static final Map<Block, Float> RATINGS = new HashMap<>();

    static {
        // Ignites you.
        put(Blocks.LAVA, HEAT_IGNITES);
        put(Blocks.LAVA_CAULDRON, HEAT_IGNITES);
        put(Blocks.FIRE, HEAT_IGNITES);
        put(Blocks.SOUL_FIRE, HEAT_IGNITES);
        put(Blocks.CAMPFIRE, HEAT_IGNITES);
        put(Blocks.SOUL_CAMPFIRE, HEAT_IGNITES);

        // Hurts on contact, no fire.
        put(Blocks.MAGMA_BLOCK, HEAT_BURNS);

        // Hot and harmless.
        put(Blocks.FURNACE, HEAT_HOT);
        put(Blocks.BLAST_FURNACE, HEAT_HOT);
        put(Blocks.SMOKER, HEAT_HOT);
        put(Blocks.TORCH, HEAT_HOT);
        put(Blocks.WALL_TORCH, HEAT_HOT);
        put(Blocks.SOUL_TORCH, HEAT_HOT);
        put(Blocks.SOUL_WALL_TORCH, HEAT_HOT);
        put(Blocks.LANTERN, HEAT_HOT);
        put(Blocks.SOUL_LANTERN, HEAT_HOT);
        put(Blocks.JACK_O_LANTERN, HEAT_HOT);
        put(Blocks.CANDLE, HEAT_HOT);

        // The worshipper village's flames are in FLAME_LIT_IDS below: their flame is only in some parts or states.
        // Deliberately absent: glowstone, sea lantern, redstone lamp, shroomlight, glow lichen, froglights - bright,
        // not hot.
    }

    /**
     * The worshipper village's flame blocks (open flames, candles, embers), all rated HOT like vanilla torches. Each
     * block's own light rule decides where and when its flame is (a torch post's top part, the altar's lit stages), so
     * a part counts as hot exactly while it gives off light.
     */
    private static final List<String> FLAME_LIT_IDS = List.of(
        // Wright pieces
        "standing_brazier",
        "temple_brazier",
        "fire_bowl",
        "torch_post",
        "lamp_post",
        "wall_sconce",
        "clay_lantern",
        "candle_cluster",
        "clay_candles",
        "skull_lamp",
        "bone_altar",
        "incense_burner",
        "clay_hearth",
        "hearth_mantel",
        "stone_forge",
        "smoking_pit",
        // The arena
        "arena_altar",
        "arena_totem"
    );

    /** Resolved from the registry on first use: the blocks are registered long before anything is rendered. */
    private static volatile Set<Block> flameLit;

    private static Set<Block> flameLit() {
        var set = flameLit;

        if (set == null) {
            var built = new java.util.HashSet<Block>();

            for (var id : FLAME_LIT_IDS) {
                net.minecraft.core.registries.BuiltInRegistries.BLOCK
                    .getOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.predator.Predator.MOD_ID, id))
                    .ifPresent(built::add);
            }

            set = flameLit = Set.copyOf(built);
        }

        return set;
    }

    private PredatorHeatSources() {
        throw new UnsupportedOperationException();
    }

    /**
     * @return the heat rating for this state, or 0 when it is not a heat source (or is a switchable one that is
     *         currently off).
     */
    /**
     * The answer per block state, worked out once. The heat scan asks up to six times per block of every hot section
     * four times a second, so a lava sea meant millions of map lookups.
     */
    private static final it.unimi.dsi.fastutil.objects.Reference2FloatOpenHashMap<BlockState> HEAT_BY_STATE =
        new it.unimi.dsi.fastutil.objects.Reference2FloatOpenHashMap<>();

    static {
        HEAT_BY_STATE.defaultReturnValue(Float.NaN);
    }

    public static float heatOf(BlockState state) {
        var cached = HEAT_BY_STATE.getFloat(state);

        if (!Float.isNaN(cached)) {
            return cached;
        }

        var heat = computeHeat(state);
        HEAT_BY_STATE.put(state, heat);
        return heat;
    }

    private static float computeHeat(BlockState state) {
        var rating = RATINGS.get(state.getBlock());

        if (rating == null) {
            // A village flame block: hot exactly where and while its own light rule says the flame is.
            return flameLit().contains(state.getBlock()) && state.getLightEmission() > 0 ? HEAT_HOT : 0.0F;
        }

        // Switchable sources: cold until lit. Blocks without the property are always on.
        if (state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT)) {
            return 0.0F;
        }

        return rating;
    }

    public static boolean isHeatSource(BlockState state) {
        return heatOf(state) > 0.0F;
    }

    private static void put(Block block, float heat) {
        RATINGS.put(block, heat);
    }
}
