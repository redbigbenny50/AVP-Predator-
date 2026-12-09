package com.predator.mixin;

import com.predator.common.registry.init.PredatorMobEffects;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stops the yautja's roar from zooming the camera. {@code RoarStunEffect} sets movement speed to zero, and vanilla's
 * FOV follows speed, so the FOV modifier is pinned to 1 while the stun is on.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class MixinAbstractClientPlayer_RoarStunNoZoom {

    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void avp_predator$noZoomWhileRoarStunned(CallbackInfoReturnable<Float> callback) {
        var player = (AbstractClientPlayer) (Object) this;

        if (player.hasEffect(PredatorMobEffects.getRoarStunHolder())) {
            callback.setReturnValue(1.0F);
        }
    }
}
