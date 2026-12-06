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
     * Dec 5 - whether a yautja put down with its feet here would be standing in a tree: on a branch or on the canopy,
     * or with leaves round its body. [stated] "they shouldn't ... spawn up there" (a yautja found sunk to its neck in a
     * jungle canopy, not moving). The game will not spawn a monster on leaves, but it will on a LOG, and a jungle
     * tree's branches run all through its crown; a yautja also counts leaves as open space (it pushes through them), so
     * a branch buried in leaves passed as a clear place to stand. The hunt's own arrival spots use the "highest block
     * that is not a leaf", which on a tree is that same branch.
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

    public static boolean anyNearbyYautja(ServerLevelAccessor serverLevelAccessor, BlockPos blockPos, int requiredDistanceInBlocks) {
        var allYautja = serverLevelAccessor.getLevel()
            .getEntities(EntityTypeTest.forClass(Yautja.class), BLibEntityPredicates.alwaysTrue());
        var requiredDistanceSquared = requiredDistanceInBlocks * requiredDistanceInBlocks;

        return allYautja.stream()
            .anyMatch(yautja -> yautja.distanceToSqr(blockPos.getX(), blockPos.getY(), blockPos.getZ()) < requiredDistanceSquared);
    }
}
