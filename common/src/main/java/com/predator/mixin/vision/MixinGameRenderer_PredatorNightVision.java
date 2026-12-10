package com.predator.mixin.vision;

import com.predator.client.vision.PredatorNightVision;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mask night vision runs at full strength. Without this, vanilla would read the player's night vision effect to find
 * its strength, and there is none, so it would crash.
 */
@Mixin(GameRenderer.class)
public abstract class MixinGameRenderer_PredatorNightVision {

    @Inject(method = "getNightVisionScale", at = @At("HEAD"), cancellable = true)
    private static void avp_predator$maskNightVisionScale(
        LivingEntity entity,
        float partialTicks,
        CallbackInfoReturnable<Float> cir
    ) {
        // Full strength while the mask is in night vision, even over a potion that is running out.
        if (PredatorNightVision.appliesTo(entity)) {
            cir.setReturnValue(1.0F);
        }
    }
}
