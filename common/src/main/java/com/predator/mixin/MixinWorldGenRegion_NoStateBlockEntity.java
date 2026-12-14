package com.predator.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Stops world generation logging "Tried to load a block entity for block ... but failed" for every AVP Predator block
 * that has no block entity in its current state (the extra parts of Wright pieces, displays, altars and statues, and so
 * on). Vanilla treats every EntityBlock as having a block entity in every state: during world generation it saves a
 * placeholder for each one, and when the chunk finishes it asks the block for the real one; ours return none for those
 * states by design, and vanilla warns. Here our blocks are asked first, and no placeholder is saved when they would
 * return none. Other mods' and vanilla blocks are left alone.
 */
@Mixin(WorldGenRegion.class)
public abstract class MixinWorldGenRegion_NoStateBlockEntity {

    @ModifyExpressionValue(
        method = "setBlock",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;hasBlockEntity()Z", ordinal = 0)
    )
    private boolean avp_predator$onlyWhenOurBlockMakesOne(
        boolean hasBlockEntity,
        @Local(argsOnly = true) BlockPos pos,
        @Local(argsOnly = true) BlockState state
    ) {
        if (!hasBlockEntity || !(state.getBlock() instanceof EntityBlock entityBlock)) {
            return hasBlockEntity;
        }

        if (!BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("avp_predator")) {
            return true;
        }

        return entityBlock.newBlockEntity(pos, state) != null;
    }
}
