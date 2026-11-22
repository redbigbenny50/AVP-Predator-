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
 * Nov 18 - [stated] the shoulder caster's lasers "also show in all vision modes": while a vision mode is running they
 * are drawn here, after it has coloured the frame, so they stay red.
 * <p>
 * ⚠ The point is the first depth clear after the world, which comes after BLib's post-effect pipeline - BLib runs it
 * right after the main target is re-bound, a few lines earlier - and before the HUD. The same on both loaders (read off
 * vanilla's and NeoForge's GameRenderer.render).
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
