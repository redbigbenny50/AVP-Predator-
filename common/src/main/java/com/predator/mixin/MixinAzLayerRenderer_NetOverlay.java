package com.predator.mixin;

import com.blib.api.client.render.v1.AzLayerRenderer;
import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.predator.client.render.net.AzNetOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Puts the capture net on everything BLib renders: every Az entity (yautja, xenomorphs) and every Az armour piece on a
 * netted wearer. {@code AzEntityRenderer} has no vanilla render layers, so {@code NetOverlayLayer} never reaches it;
 * this hooks the pipeline's own layer pass instead.
 */
@Mixin(value = AzLayerRenderer.class, remap = false)
public abstract class MixinAzLayerRenderer_NetOverlay<K, T> {

    @Inject(method = "applyRenderLayers", at = @At("TAIL"))
    private void avp_predator$netOverlay(AzRendererPipelineContext<K, T> context, CallbackInfo callback) {
        AzNetOverlay.render(context);
    }
}
