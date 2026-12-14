package com.predator.mixin.vision;

import com.blib.api.client.posteffect.v1.BLibPostEffectFramework;
import com.blib.api.client.render.v1.entity.AzEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.client.vision.PredatorHeatMaterials;
import com.predator.client.vision.PredatorVisionClassification;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vision classification for creatures rendered through BLib's animation renderer. {@link AzEntityRenderer} is not a
 * {@code LivingEntityRenderer}, so BLib mobs (every xenomorph) fell between
 * {@code MixinLivingEntityRenderer_VisionPerBoneLight} and
 * {@code MixinEntityRenderDispatcher_VisionNonLivingBackground} (which skips living entities). Unclassified, their mask
 * held whatever was last written there, so thermal and EM results were a race.
 */
@Mixin(AzEntityRenderer.class)
public abstract class MixinAzEntityRenderer_VisionClassification {

    /** Per-render frame: {@code [pushedLaneA, pushedLaneB, pushedMaterialId]}. A stack, so mounts nest safely. */
    private static final ThreadLocal<com.predator.client.vision.VisionFrameStack> FRAME_STACK =
        ThreadLocal.withInitial(com.predator.client.vision.VisionFrameStack::new);

    @Inject(method = "render", at = @At("HEAD"))
    private void avp_predator$pushVisionState(
        Entity entity,
        float entityYaw,
        float partialTick,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        CallbackInfo ci
    ) {
        // Always push a frame even when bailing: RETURN pops unconditionally, so the two must stay paired.
        var frames = FRAME_STACK.get();
        frames.push();

        // Under a shader pack, skip the pack's own passes but take part in BLib's classification pass, which draws
        // into BLib's private framebuffer for the vision to sample.
        if (
            BLibPostEffectFramework.isShaderModActive()
                && !BLibPostEffectFramework.isClassificationPassActive()
        ) {
            return;
        }

        // No thermal or EM on either side of the view (nothing showing, or night vision, which only recolours the
        // scene): nothing reads the material id or the lanes, and the batch flushes below would only cost draw calls.
        // The frame above is still pushed, so RETURN stays paired.
        if (
            !com.predator.client.vision.PredatorVisionPostEffects.isRunning()
                || !PredatorVisionClassification.isClassifying()
        ) {
            return;
        }

        var materialId = PredatorHeatMaterials.materialIdFor(entity);

        if (materialId != 0) {
            // Flush first: vertices already queued belong to whatever was current before this entity.
            com.predator.client.vision.VisionBatchFlush.flush(buffer);

            BLibPostEffectFramework.pushMaterialId(materialId);
            frames.set(1 << 2);
        }

        if (!(entity instanceof LivingEntity living)) {
            return;
        }

        var classification = PredatorVisionClassification.classify(living);

        if (classification.isInactive()) {
            return;
        }

        var pushLaneA = classification.isBackgroundUnderOld();
        var pushLaneB = classification.isBackgroundUnderNew();

        if (!pushLaneA && !pushLaneB) {
            return;
        }

        com.predator.client.vision.VisionBatchFlush.flush(buffer);

        if (pushLaneA) {
            BLibPostEffectFramework.pushBackgroundEntity();
            frames.set(1 << 0);
        }

        if (pushLaneB) {
            BLibPostEffectFramework.pushBackgroundEntityB();
            frames.set(1 << 1);
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void avp_predator$popVisionState(
        Entity entity,
        float entityYaw,
        float partialTick,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        CallbackInfo ci
    ) {
        var stack = FRAME_STACK.get();

        if (stack.isEmpty()) {
            return;
        }

        var frame = stack.pop();

        if ((frame & (1 << 0)) == 0 && (frame & (1 << 1)) == 0 && (frame & (1 << 2)) == 0) {
            return;
        }

        // One flush covers all three: this entity's vertices must be drawn under its own uniforms before they change.
        com.predator.client.vision.VisionBatchFlush.flush(buffer);

        if ((frame & (1 << 1)) != 0) {
            BLibPostEffectFramework.popBackgroundEntityB();
        }

        if ((frame & (1 << 0)) != 0) {
            BLibPostEffectFramework.popBackgroundEntity();
        }

        if ((frame & (1 << 2)) != 0) {
            BLibPostEffectFramework.popMaterialId();
        }
    }
}
