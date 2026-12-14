package com.predator.mixin.vision;

import com.blib.api.client.posteffect.v1.BLibPerBoneLightContext;
import com.blib.api.client.posteffect.v1.BLibPostEffectFramework;
import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.client.vision.PredatorHeatMaterials;
import com.predator.client.vision.PredatorVisionClassification;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks {@code LivingEntityRenderer.render} while a non-regular vision mode is active;
 * {@link PredatorVisionClassification} decides how each entity is drawn. HEAD records what it pushed on a stack so
 * RETURN pops exactly that, even if the mode or transition changes mid-render (a mismatch would leak BLib lane depths
 * into later entities). The buffer is flushed at background boundaries because uniforms are only applied when the batch
 * draws; otherwise every entity in a batch would take the last one's flags.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class MixinLivingEntityRenderer_VisionPerBoneLight {

    /**
     * Per render: {@code [pushedLaneA, pushedLaneB, pushedPerBoneLight, pushedMaterialId]} as 0/1. A stack so nested
     * renders (a passenger inside its mount's render) compose. Render thread only.
     */
    private static final ThreadLocal<com.predator.client.vision.VisionFrameStack> FRAME_STACK =
        ThreadLocal.withInitial(com.predator.client.vision.VisionFrameStack::new);

    @Inject(method = "render", at = @At("HEAD"))
    private void predator$visionPushContext(
        LivingEntity entity,
        float entityYaw,
        float partialTicks,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        CallbackInfo ci
    ) {
        // Always push a frame, even when bailing: RETURN pops unconditionally.
        var frames = FRAME_STACK.get();
        frames.push();

        // With a shader mod active, skip the pack's own passes but take part in BLib's classification pass, which
        // draws into BLib's private framebuffer that the vision samples.
        if (
            BLibPostEffectFramework.isShaderModActive()
                && !BLibPostEffectFramework.isClassificationPassActive()
        ) {
            return;
        }

        // No vision showing (off, third person, spectator): nothing reads the lanes or the material id, so skip the
        // classification and the batch flushes. The frame above is still pushed, so RETURN stays paired.
        if (!com.predator.client.vision.PredatorVisionPostEffects.isRunning()) {
            return;
        }

        var classification = PredatorVisionClassification.classify(entity);

        if (classification.isInactive()) {
            return;
        }

        var pushLaneA = classification.isBackgroundUnderOld();
        var pushLaneB = classification.isBackgroundUnderNew();

        if (pushLaneA || pushLaneB) {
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

        // Warm-blooded tagging is independent of visibility. Flushing first makes the material id per entity rather
        // than per batch.
        var materialId = PredatorHeatMaterials.materialIdFor(entity);

        if (materialId != 0) {
            com.predator.client.vision.VisionBatchFlush.flush(buffer);

            BLibPostEffectFramework.pushMaterialId(materialId);
            frames.set(1 << 3);
        }

        if (!classification.anyVisible()) {
            return;
        }

        var mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.getMainCamera();

        if (mc.level == null || !camera.isInitialized()) {
            return;
        }

        var visibleMode = PredatorVisionClassification.visibleMode(entity);
        var hotTag = visibleMode != null ? visibleMode.hotTag() : null;
        var hot = hotTag != null && entity.getType().is(hotTag);
        var blockLightFloor = hot ? 14 : 7;

        // avp_human's Cold-Blooded gene reads the creature cooler, down to half as bright at 100%. Read through BLib's
        // registry, so no avp_human dependency (absent mod = no change).
        var coldBlooded = predator$coldBlooded(entity);
        if (coldBlooded > 0) {
            blockLightFloor = Math.max(1, blockLightFloor - (int) Math.round(blockLightFloor * 0.5 * coldBlooded));
        }

        BLibPerBoneLightContext.push(mc.level, camera.getPosition(), blockLightFloor);
        frames.set(1 << 2);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void predator$visionPopContext(
        LivingEntity entity,
        float entityYaw,
        float partialTicks,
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
        var poppedLaneA = (frame & (1 << 0)) != 0;
        var poppedLaneB = (frame & (1 << 1)) != 0;
        var poppedPerBoneLight = (frame & (1 << 2)) != 0;
        var poppedMaterialId = (frame & (1 << 3)) != 0;

        if (poppedMaterialId) {
            com.predator.client.vision.VisionBatchFlush.flush(buffer);

            BLibPostEffectFramework.popMaterialId();
        }

        if (poppedPerBoneLight) {
            BLibPerBoneLightContext.pop();
        }

        if (poppedLaneA || poppedLaneB) {
            com.predator.client.vision.VisionBatchFlush.flush(buffer);

            if (poppedLaneB) {
                BLibPostEffectFramework.popBackgroundEntityB();
            }

            if (poppedLaneA) {
                BLibPostEffectFramework.popBackgroundEntity();
            }
        }
    }

    @org.spongepowered.asm.mixin.Unique
    private static com.blib.api.common.data_sync.v1.model.DataSyncKey<?> predator$geneFlagsKey;

    @org.spongepowered.asm.mixin.Unique
    private static boolean predator$geneFlagsLooked;

    /** Cold-Blooded 0..1 from avp_human's packed gene flags (bits 0-6, percent), or 0 without avp_human. */
    @org.spongepowered.asm.mixin.Unique
    private static double predator$coldBlooded(LivingEntity entity) {
        if (!predator$geneFlagsLooked) {
            predator$geneFlagsLooked = true;
            predator$geneFlagsKey = com.blib.api.common.registry.v1.BLibBuiltInRegistries.DATA_SYNC_KEYS.get(
                net.minecraft.resources.ResourceLocation.parse("avp_human:entity_gene_flags")
            );
        }

        if (predator$geneFlagsKey == null) {
            return 0.0;
        }

        var value = ((com.blib.api.common.data_sync.v1.model.DataUser) entity).getDataContainer().get(predator$geneFlagsKey);
        return value instanceof Integer flags ? (flags & 0x7F) / 100.0 : 0.0;
    }
}
