package com.predator.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 23 audit - a yautja CLASS egg used on a monster spawner keeps its class.
 * <p>
 * ⚠ Vanilla only copies the egg's entity TYPE into the spawner (Spawner#setEntityId), and every yautja egg is the same
 * type, so an Elder or Wolf egg turned the spawner into a Blooded spawner. Right after vanilla sets the type, this adds
 * the egg's SpawnClass to the spawner's next spawn, which Yautja#readAdditionalSaveData reads when it spawns one.
 * <p>
 * Only for eggs that carry a SpawnClass, so every other egg (and the classic Blooded egg) behaves exactly as vanilla.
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

        if (!(level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawnerEntity)) {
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

        // ⚠ No SpawnPotentials are written by setEntityId, so load() falls back to this SpawnData for every spawn.
        saved.remove("SpawnPotentials");
        spawner.load(level, pos, saved);
        spawnerEntity.setChanged();
    }
}
