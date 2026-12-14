package com.predator.mixin.vision;

import com.blib.api.client.posteffect.v1.BLibPostEffectFramework;
import com.predator.client.vision.PredatorVisionClassification;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While a vision mode that sorts entities is shown (thermal or EM, either side of a wipe; never in third person or for
 * a spectator), swaps translucent entity render types for cutout ones. Blending applies to every MRT attachment, and on
 * some drivers it zeroes the mask write, hiding the entity from the vision (players and piglins hit this). Cutout only
 * hard-edges the rare semi-transparent pixel.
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
            !PredatorVisionClassification.isClassifying()
                || (BLibPostEffectFramework.isShaderModActive()
                    && !BLibPostEffectFramework.isClassificationPassActive())
        ) {
            return;
        }

        var rt = cir.getReturnValue();

        if (rt == null) {
            return;
        }

        if (avp_predator$isTranslucent(rt)) {
            // noinspection unchecked
            var self = (LivingEntityRenderer<LivingEntity, ?>) (Object) this;
            cir.setReturnValue(RenderType.entityCutoutNoCull(self.getTextureLocation(livingEntity)));
        }
    }

    /**
     * Render types are memoized, so the answer is kept per instance. RenderType.toString() builds a long string of the
     * whole render state, which was being done for every mob every frame.
     */
    @org.spongepowered.asm.mixin.Unique
    private static final java.util.Map<RenderType, Boolean> avp_predator$TRANSLUCENT =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    @org.spongepowered.asm.mixin.Unique
    private static boolean avp_predator$isTranslucent(RenderType rt) {
        var cached = avp_predator$TRANSLUCENT.get(rt);

        if (cached != null) {
            return cached;
        }

        var name = rt.toString();
        var translucent = name.contains("entity_translucent") || name.contains("item_entity_translucent_cull");
        avp_predator$TRANSLUCENT.put(rt, translucent);
        return translucent;
    }
}
