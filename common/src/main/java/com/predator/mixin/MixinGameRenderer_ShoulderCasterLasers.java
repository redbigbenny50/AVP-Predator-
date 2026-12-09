package com.predator.mixin;

import com.predator.client.shouldercaster.ShoulderCasterLasers;
import com.predator.client.shouldercaster.ShoulderCasterState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the shoulder caster's lasers after a vision mode has coloured the frame, so they stay red in every mode. Hooked
 * at the first depth clear after the world: after BLib's post-effect pipeline, before the HUD, on both loaders.
 */
@Mixin(GameRenderer.class)
public abstract class MixinGameRenderer_ShoulderCasterLasers {

    @Inject(
        method = "render",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;clear(IZ)V", ordinal = 0)
    )
    private void avp_predator$shoulderCasterLasersOverVision(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        ShoulderCasterLasers.renderOverVision(deltaTracker.getGameTimeDeltaPartialTick(false));
        ShoulderCasterState.consumeLevelDrawn();
    }
}
