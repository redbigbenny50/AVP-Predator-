package com.predator.mixin;

import com.predator.client.input.CombiStickDelayedBlockStrike;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Holds block breaking back until the thrust lands, matching the entity strike delay. Block damage does not go through
 * {@code Player.attack} (CombiStickDelayedStrike), so it is handled here on {@code startDestroyBlock} and
 * {@code continueDestroyBlock}.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MixinMultiPlayerGameMode_CombiStickStrikeDelay {

    @Inject(method = "startDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void avp_predator$holdStartDestroy(
        BlockPos pos,
        Direction face,
        CallbackInfoReturnable<Boolean> callback
    ) {
        if (CombiStickDelayedBlockStrike.defer(pos, face)) {
            callback.setReturnValue(false);
        }
    }

    /**
     * Continuous mining is suppressed during the wind-up rather than deferred: it fires every tick and has no single
     * moment to replay.
     */
    @Inject(method = "continueDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void avp_predator$holdContinueDestroy(
        BlockPos pos,
        Direction face,
        CallbackInfoReturnable<Boolean> callback
    ) {
        // Only while the thrust is still on its way; once the deferred break has started, mining carries on normally.
        // Cancelled for as long as the spear was out, no block could ever be mined with it.
        if (CombiStickDelayedBlockStrike.isWindingUp()) {
            callback.setReturnValue(false);
        }
    }

}
