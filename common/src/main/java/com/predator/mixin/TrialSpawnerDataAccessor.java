package com.predator.mixin;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes {@code TrialSpawnerData.getOrCreateNextSpawnData}, which is protected. Used only by
 * {@code MixinSpawnEggItem_SpawnerClass} to add a yautja egg's class to a trial spawner's next spawn.
 */
@Mixin(TrialSpawnerData.class)
public interface TrialSpawnerDataAccessor {

    @Invoker("getOrCreateNextSpawnData")
    SpawnData predator$getOrCreateNextSpawnData(TrialSpawner spawner, RandomSource random);
}
