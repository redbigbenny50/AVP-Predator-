package com.predator.mixin.vision;

import com.blib.api.client.posteffect.v1.BLibPostEffectFramework;
import com.predator.client.vision.PredatorVisionAccessor;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While a vision mode is on, swaps translucent entity render types for cutout ones. Blending applies to every MRT
 * attachment, and on some drivers it zeroes the mask write, hiding the entity from the vision (players and piglins hit
 * this). Cutout only hard-edges the rare semi-transparent pixel.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class MixinLivingEntityRenderer_VisionRenderType {

    @Inject(method = "getRenderType", at = @At("RETURN"), cancellable = true)
    private void predator$forceCutoutForVision(
        LivingEntity livingEntity,
        boolean bodyVisible,
        boolean translucent,
        boolean glowing,
        CallbackInfoReturnable<RenderType> cir
    ) {
        // Under a shader pack, skip the pack's own passes but still take part in BLib's classification pass, which
        // draws into BLib's private framebuffer for the vision.
        if (
            !PredatorVisionAccessor.isAnyVisionActive()
                || (BLibPostEffectFramework.isShaderModActive()
                    && !BLibPostEffectFramework.isClassificationPassActive())
        ) {
            return;
        }

        var rt = cir.getReturnValue();

        if (rt == null) {
            return;
        }

        var name = rt.toString();

        if (name.contains("entity_translucent") || name.contains("item_entity_translucent_cull")) {
            // noinspection unchecked
            var self = (LivingEntityRenderer<LivingEntity, ?>) (Object) this;
            cir.setReturnValue(RenderType.entityCutoutNoCull(self.getTextureLocation(livingEntity)));
        }
    }
}
