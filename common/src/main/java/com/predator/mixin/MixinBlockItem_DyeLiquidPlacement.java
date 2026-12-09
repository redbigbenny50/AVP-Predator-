package com.predator.mixin;

import com.predator.common.gameplay.dye.DyeFluid;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A block that carries its own fluid (kelp, seagrass, sea pickles, coral) cannot be placed into dye liquid. Dye is in
 * the minecraft:water tag and those blocks hold a vanilla water source, so placing one would turn dye into real water
 * sources. Solid blocks still replace dye, waterloggable blocks check for exactly Fluids.WATER, and natural spread
 * looks for the exact water block, so neither is affected.
 */
@Mixin(BlockItem.class)
public abstract class MixinBlockItem_DyeLiquidPlacement {

    @Inject(method = "canPlace", at = @At("HEAD"), cancellable = true)
    private void avp_predator$noFluidCarriersInDye(BlockPlaceContext context, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        var target = context.getLevel().getFluidState(context.getClickedPos());

        if (!(target.getType() instanceof DyeFluid)) {
            return;
        }

        var carried = state.getFluidState();

        if (!carried.isEmpty() && !(carried.getType() instanceof DyeFluid)) {
            cir.setReturnValue(false);
        }
    }
}
