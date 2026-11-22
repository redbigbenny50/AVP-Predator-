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
 * Nov 7 - [stated] "kelp, seagrass and other things that can turn flowing into source blocks don't work" in dye.
 * <p>
 * Dye liquid is in the minecraft:water tag, and kelp and seagrass accept ANY water-tag source (verified in their
 * getStateForPlacement bytecode: FluidState.is(FluidTags.WATER) and amount 8). Both always hold a VANILLA water source,
 * so placing one in dye would swap the dye for real water - a way to make sources out of dye. Sea pickles, coral and
 * anything else that carries a fluid of its own are the same risk.
 * <p>
 * Rule: a block that carries its own fluid can't be placed into dye liquid. Solid blocks still replace dye as usual,
 * and waterloggable blocks were never at risk (they check for exactly Fluids.WATER). Natural spread is not affected
 * either: kelp growth and bone-meal sea plants look for the exact water block.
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
