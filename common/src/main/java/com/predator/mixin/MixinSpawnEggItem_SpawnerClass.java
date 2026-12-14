package com.predator.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A yautja class egg used on a monster spawner or a trial spawner keeps its class. Vanilla copies only the entity type,
 * and every yautja egg is the same type, so this adds the egg's SpawnClass to the spawner's next spawn (read by
 * Yautja#readAdditionalSaveData). A trial spawner, like vanilla's own egg override there, keeps it only until the
 * spawner resets. Eggs without a SpawnClass behave exactly as vanilla.
 */
@Mixin(SpawnEggItem.class)
public abstract class MixinSpawnEggItem_SpawnerClass {

    @Inject(
        method = "useOn",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Spawner;setEntityId(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/util/RandomSource;)V",
            shift = At.Shift.AFTER
        )
    )
    private void avp_predator$keepSpawnClass(UseOnContext context, CallbackInfoReturnable<InteractionResult> callback) {
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return;
        }

        var data = context.getItemInHand().get(DataComponents.ENTITY_DATA);

        if (data == null) {
            return;
        }

        var spawnClass = data.copyTag().getString("SpawnClass");

        if (spawnClass.isEmpty()) {
            return;
        }

        var pos = context.getClickedPos();
        var blockEntity = level.getBlockEntity(pos);

        // Vanilla's setEntityId has just made the trial spawner's next spawn and written the id into it; the class
        // goes into the same entity tag. Vanilla sends the block update right after this, so clients see it too.
        if (blockEntity instanceof TrialSpawnerBlockEntity trialEntity) {
            var trialSpawner = trialEntity.getTrialSpawner();
            var next = ((TrialSpawnerDataAccessor) trialSpawner.getData())
                .predator$getOrCreateNextSpawnData(trialSpawner, level.getRandom());

            next.getEntityToSpawn().putString("SpawnClass", spawnClass);
            trialEntity.setChanged();
            return;
        }

        if (!(blockEntity instanceof SpawnerBlockEntity spawnerEntity)) {
            return;
        }

        var spawner = spawnerEntity.getSpawner();
        var saved = spawner.save(new CompoundTag());

        if (!saved.contains("SpawnData", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            return;
        }

        var spawnData = saved.getCompound("SpawnData");
        var entity = spawnData.getCompound("entity");

        entity.putString("SpawnClass", spawnClass);
        spawnData.put("entity", entity);
        saved.put("SpawnData", spawnData);

        // setEntityId writes no SpawnPotentials, so load() falls back to this SpawnData for every spawn.
        saved.remove("SpawnPotentials");
        spawner.load(level, pos, saved);
        spawnerEntity.setChanged();
    }
}
