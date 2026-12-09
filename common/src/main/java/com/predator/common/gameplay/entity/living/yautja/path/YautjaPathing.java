package com.predator.common.gameplay.entity.living.yautja.path;

import com.blib.api.common.pathfinding.v1.cache.TerrainCacheRegistry;
import com.blib.api.common.pathfinding.v1.evaluator.PathBlockBreakPolicy;
import com.blib.api.common.pathfinding.v1.evaluator.PathBlockBreakingConfig;
import com.blib.api.common.pathfinding.v1.evaluator.PathCrawlConfig;
import com.blib.api.common.pathfinding.v1.evaluator.PathLeapConfig;
import com.blib.api.common.pathfinding.v1.evaluator.PathWaterConfig;
import com.blib.api.common.pathfinding.v1.evaluator.TerrainEvaluatorConfig;
import com.blib.api.common.pathfinding.v1.feature.PathfindingFeature;
import com.blib.api.common.pathfinding.v1.feature.PathfindingProfile;
import com.blib.api.common.pathfinding.v1.navigator.PathNavigator;
import com.blib.api.common.pathfinding.v1.navigator.PathNavigatorConfig;
import com.blib.api.common.pathfinding.v1.search.SearchConfig;
import com.blib.api.common.pathfinding.v1.terrain.TerrainClassifiers;
import com.blib.api.common.pathfinding.v1.terrain.TerrainType;
import net.minecraft.world.level.Level;

/**
 * The yautja's BLib pathfinding. Two navigators, picked by {@code Yautja.getPathNavigator}: stalking avoids water (it
 * shorts the cloak) with a heavy water cost, while pursuit swims and dives at ground cost. Both may break blocks up to
 * {@code MAX_BREAKABLE_HARDNESS} unless {@link #isBlacklisted} says no, never open doors, and plan crawls and leaps.
 */
public final class YautjaPathing {

    /**
     * The top of the breakable hardness window, refined by the blacklist. 4.5 takes in stone, deepslate and its ores,
     * and cobwebs, but not iron blocks (5.0) or obsidian. The bottom is 0: anything below is unbreakable in vanilla.
     */
    private static final float MAX_BREAKABLE_HARDNESS = 4.5F;

    /**
     * How many blocks it will break in one path step. Three, not the xenomorphs' two: BLib counts every block the
     * hitbox overlaps, and a 2.48-tall yautja spans three.
     */
    private static final int MAX_BLOCKS_PER_EDGE = 3;

    private static final float FLAT_COST_PER_BLOCK = 4.0F;

    private static final float COST_PER_HARDNESS = 8.0F;

    private static final float DAMAGE_PER_TICK = 50.0F;

    /** Same as the xenomorphs. A yautja will drop a long way rather than take the long way round. */
    private static final int MAX_FALL_DISTANCE = 14;

    /** In geo units, matching the entity's 0.7 x 2.48 hitbox rounded up. */
    private static final int ENTITY_WIDTH = 1;

    private static final int ENTITY_HEIGHT = 3;

    /** How deep water must be to count as swimming rather than wading: 0.4 of entity height, as for xenomorphs. */
    private static final int SWIM_HEIGHT = (int) Math.ceil(ENTITY_HEIGHT * 0.4F);

    /**
     * Blocks of headroom a crawling yautja needs. 1, not 2: at 2, gaps it can walk through would be planned as crawls.
     */
    private static final int CRAWL_HEIGHT = 1;

    /**
     * How much more a block of water costs than dry ground while stalking: a long detour wins, but finite so it is
     * never stuck. (Xenomorphs use 1.5, a mild preference.)
     */
    private static final float STALK_WATER_COST = 8.0F;

    /**
     * The blacklist half of the rule; BLib applies the hardness window itself. Reads the block state only: BLib calls
     * it during asynchronous path planning.
     */
    private static final PathBlockBreakPolicy NOT_BLACKLISTED = (level, pos, state) -> !isBlacklisted(state);

    /**
     * {@return whether a yautja may break this block} The whole rule, window and blacklist, for code that breaks blocks
     * outside BLib's path executor (the climb breaking through a ceiling).
     */
    public static boolean canBreak(net.minecraft.world.level.block.state.BlockState state) {
        var hardness = state.getBlock().defaultDestroyTime();

        return hardness >= 0.0F && hardness <= MAX_BREAKABLE_HARDNESS && !isBlacklisted(state);
    }

    /**
     * {@return whether a block is off limits even though it sits inside the hardness window}
     * <p>
     * Doors, trapdoors and fence gates; anything with a block entity (breaking a container would spill it); metal, by
     * sound type, so other mods' metal counts (lanterns are left breakable); avp_human's industrial families, by their
     * tags; and the {@code avp_predator:yautja_unbreakable} tag.
     */
    public static boolean isBlacklisted(net.minecraft.world.level.block.state.BlockState state) {
        var block = state.getBlock();

        if (
            block instanceof net.minecraft.world.level.block.DoorBlock
                || block instanceof net.minecraft.world.level.block.TrapDoorBlock
                || block instanceof net.minecraft.world.level.block.FenceGateBlock
        ) {
            return true;
        }

        if (state.hasBlockEntity()) {
            return true;
        }

        if (isMetal(state.getSoundType())) {
            return true;
        }

        for (var family : INDUSTRIAL_FAMILIES) {
            if (state.is(family)) {
                return true;
            }
        }

        return state.is(com.predator.common.registry.tag.PredatorBlockTags.YAUTJA_UNBREAKABLE);
    }

    /**
     * avp_human's industrial block families, by its own tags. Built from strings, never avp_human's classes: it is
     * optional, and a tag named by string is simply empty without it.
     */
    private static final java.util.List<net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block>> INDUSTRIAL_FAMILIES =
        java.util.stream.Stream.of("steel", "plastic", "titanium", "ferroaluminum", "industrial_glass", "industrial_concrete")
            .map(
                path -> net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.BLOCK,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_human", path)
                )
            )
            .toList();

    private static boolean isMetal(net.minecraft.world.level.block.SoundType sound) {
        return sound == net.minecraft.world.level.block.SoundType.METAL
            || sound == net.minecraft.world.level.block.SoundType.ANVIL
            || sound == net.minecraft.world.level.block.SoundType.CHAIN
            || sound == net.minecraft.world.level.block.SoundType.COPPER
            || sound == net.minecraft.world.level.block.SoundType.COPPER_BULB
            || sound == net.minecraft.world.level.block.SoundType.COPPER_GRATE
            || sound == net.minecraft.world.level.block.SoundType.NETHERITE_BLOCK
            || sound == net.minecraft.world.level.block.SoundType.ANCIENT_DEBRIS
            || sound == net.minecraft.world.level.block.SoundType.LODESTONE
            || sound == net.minecraft.world.level.block.SoundType.VAULT
            || sound == net.minecraft.world.level.block.SoundType.TRIAL_SPAWNER
            || sound == net.minecraft.world.level.block.SoundType.HEAVY_CORE;
    }

    private static final PathBlockBreakingConfig BLOCK_BREAKING = new PathBlockBreakingConfig(
        true,
        MAX_BLOCKS_PER_EDGE,
        MAX_BREAKABLE_HARDNESS,
        FLAT_COST_PER_BLOCK,
        COST_PER_HARDNESS,
        DAMAGE_PER_TICK,
        NOT_BLACKLISTED
    );

    private YautjaPathing() {
        throw new UnsupportedOperationException();
    }

    /**
     * Cloaked and hunting: water is expensive but not impossible. Don't switch to GROUND_ONLY: a yautja already in
     * water would then have no valid start node and could never path out.
     */
    public static PathNavigator createStalkNavigator(Level level, float followRange) {
        var evaluator = baseEvaluator()
            .addTerrain(TerrainType.GROUND, 1.0F)
            .addTerrain(TerrainType.WATER, STALK_WATER_COST)
            .withTerrainClassifier(TerrainClassifiers.GROUND_AND_WATER)
            .withWaterConfig(PathWaterConfig.enabled(SWIM_HEIGHT))
            .build();

        return build(level, evaluator, followRange);
    }

    /** Committed to a target: water is just more ground, and it will follow prey under the surface. */
    public static PathNavigator createPursuitNavigator(Level level, float followRange) {
        var evaluator = baseEvaluator()
            .addTerrain(TerrainType.GROUND, 1.0F)
            // Equal to ground: mid-chase, a water malus would make it hesitate at the shoreline.
            .addTerrain(TerrainType.WATER, 1.0F)
            .withTerrainClassifier(TerrainClassifiers.GROUND_AND_WATER)
            .withWaterConfig(PathWaterConfig.enabled(SWIM_HEIGHT))
            .build();

        return build(level, evaluator, followRange);
    }

    /**
     * The planned leap: 4 blocks of gap from a standstill, 7 with a run-up, as {@link YautjaJump} uses. Lets routes
     * cross gaps (and streams, while stalking); walking is still preferred. {@link YautjaJump} remains the fallback at
     * edges the route did not plan a leap for.
     */
    private static final PathLeapConfig LEAP = PathLeapConfig.of(4, 7);

    private static TerrainEvaluatorConfig.Builder baseEvaluator() {
        return TerrainEvaluatorConfig.builder()
            .withEntitySize(ENTITY_WIDTH, ENTITY_HEIGHT)
            .withLeapConfig(LEAP)
            // Crawling lets a 2.48-tall yautja follow prey through low gaps; the cost malus keeps walking preferred.
            // Both navigators get it.
            .withCrawlConfig(PathCrawlConfig.enabled(CRAWL_HEIGHT))
            .withBlockBreakingConfig(BLOCK_BREAKING)
            .withMaxFallDistance(MAX_FALL_DISTANCE)
            // A yautja neither opens nor breaks a door, though it can still hit you through one (see
            // Yautja.registerGoals).
            .withCanOpenDoors(false);
    }

    private static PathNavigator build(Level level, TerrainEvaluatorConfig evaluator, float followRange) {
        var config = PathNavigatorConfig.builder(evaluator)
            .withSearchConfig(SearchConfig.fromFollowRange(followRange))
            // LEGACY_PERMISSIVE has block breaking off, and the profile is the master switch: without this the
            // breaking config above does nothing.
            .withPathfindingFeatures(
                PathfindingProfile.LEGACY_PERMISSIVE.features()
                    .with(PathfindingFeature.BLOCK_BREAKING, true)
            )
            .build();

        // Shared cache per level and classifier, so every yautja reuses it instead of reclassifying chunks per mob.
        return new PathNavigator(
            level,
            config,
            TerrainCacheRegistry.getOrCreate(level, evaluator.getTerrainClassifier())
        );
    }
}
