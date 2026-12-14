package com.predator.common.gameplay.entity.living.yautja;

import com.blib.api.common.entity.v1.BLibEntityPredicates;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.entity.EntityTypeTest;

public class YautjaSpawning {

    private static final int MIN_Y_LEVEL = 62;

    private static final int MINIMUM_DISTANCE_BETWEEN_YAUTJA_IN_BLOCKS = 32 * 16; // 32 chunks * 16 blocks each chunk.

    public static final SpawnPlacements.SpawnPredicate<Yautja> PREDICATE = (
        entityType,
        serverLevelAccessor,
        mobSpawnType,
        blockPos,
        randomSource
    ) -> blockPos.getY() >= MIN_Y_LEVEL &&
        checkSpawnRules(entityType, serverLevelAccessor, mobSpawnType, blockPos, randomSource);

    public static boolean checkSpawnRules(
        EntityType<? extends Monster> entityType,
        ServerLevelAccessor serverLevelAccessor,
        MobSpawnType mobSpawnType,
        BlockPos blockPos,
        RandomSource randomSource
    ) {
        return serverLevelAccessor.getDifficulty() != Difficulty.PEACEFUL
            && !isInTree(serverLevelAccessor, blockPos)
            && Mob.checkMobSpawnRules(entityType, serverLevelAccessor, mobSpawnType, blockPos, randomSource)
            && !anyNearbyYautja(serverLevelAccessor, blockPos, MINIMUM_DISTANCE_BETWEEN_YAUTJA_IN_BLOCKS);
    }

    /**
     * Whether a yautja with its feet here would stand in a tree: on a log or leaves, or with leaves round its body.
     * Monsters can't spawn on leaves but can on a log, and a yautja treats leaves as open space, so a buried jungle
     * branch passed as a clear place to stand and left it stuck in the canopy.
     */
    public static boolean isInTree(net.minecraft.world.level.BlockGetter level, BlockPos feet) {
        var below = level.getBlockState(feet.below());

        if (below.is(net.minecraft.tags.BlockTags.LOGS) || below.is(net.minecraft.tags.BlockTags.LEAVES)) {
            return true;
        }

        for (var up = 0; up < 3; up++) {
            if (level.getBlockState(feet.above(up)).is(net.minecraft.tags.BlockTags.LEAVES)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Where each level's yautja stood, found once per game tick and shared by every spawn attempt in that tick: a
     * spawning pass asks this many times, and each ask used to walk every entity in the level. Positions only, so the
     * level is not held by its own entities; the map itself is weak.
     */
    private static final java.util.Map<net.minecraft.server.level.ServerLevel, YautjaPositions> POSITIONS =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static final class YautjaPositions {

        volatile long tick = Long.MIN_VALUE / 2;

        volatile double[] xyz = new double[0];
    }

    /**
     * Adds a yautja being spawned now to this tick's positions, so a second spawn later in the same tick (the next of a
     * pack's three tries, or another chunk) still sees it and keeps its distance, as the old full scan did.
     */
    public static void noteSpawning(net.minecraft.server.level.ServerLevel level, double x, double y, double z) {
        var positions = POSITIONS.get(level);
        if (positions == null || positions.tick != level.getGameTime()) {
            return; // no snapshot this tick: the next ask scans the level, which then includes it
        }
        synchronized (positions) {
            var old = positions.xyz;
            var grown = java.util.Arrays.copyOf(old, old.length + 3);
            grown[old.length] = x;
            grown[old.length + 1] = y;
            grown[old.length + 2] = z;
            positions.xyz = grown;
        }
    }

    public static boolean anyNearbyYautja(ServerLevelAccessor serverLevelAccessor, BlockPos blockPos, int requiredDistanceInBlocks) {
        var level = serverLevelAccessor.getLevel();
        var positions = POSITIONS.computeIfAbsent(level, $ -> new YautjaPositions());
        var now = level.getGameTime();

        if (positions.tick != now) {
            var allYautja = level.getEntities(EntityTypeTest.forClass(Yautja.class), BLibEntityPredicates.alwaysTrue());
            var xyz = new double[allYautja.size() * 3];
            var i = 0;

            for (var yautja : allYautja) {
                xyz[i++] = yautja.getX();
                xyz[i++] = yautja.getY();
                xyz[i++] = yautja.getZ();
            }

            positions.xyz = xyz;
            positions.tick = now;
        }

        var requiredDistanceSquared = (double) requiredDistanceInBlocks * requiredDistanceInBlocks;
        var xyz = positions.xyz;

        for (var i = 0; i < xyz.length; i += 3) {
            var dx = xyz[i] - blockPos.getX();
            var dy = xyz[i + 1] - blockPos.getY();
            var dz = xyz[i + 2] - blockPos.getZ();

            if (dx * dx + dy * dy + dz * dz < requiredDistanceSquared) {
                return true;
            }
        }

        return false;
    }
}
