package com.predator.mixin.vision;

import com.blib.api.client.posteffect.v1.BLibPostEffectFramework;
import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.client.vision.PredatorVisionClassification;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Background-flag push for block entities (chests, signs, banners, beds and the like). Many of their renderers use
 * {@code rendertype_entity_*} types, which BLib's patcher classifies as entity, so without this the vision would show
 * them as warm foreground entities. RETURN pops by the frame HEAD recorded, since recomputing could mismatch and leak
 * BLib lane depth.
 */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class MixinBlockEntityRenderDispatcher_VisionBackground {

    private static final ThreadLocal<com.predator.client.vision.VisionFrameStack> FRAME_STACK =
        ThreadLocal.withInitial(com.predator.client.vision.VisionFrameStack::new);

    @Inject(method = "render", at = @At("HEAD"))
    private void predator$pushBackgroundForBlockEntity(
        BlockEntity blockEntity,
        float partialTicks,
        PoseStack poseStack,
        MultiBufferSource buffer,
        CallbackInfo ci
    ) {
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

        // No vision showing (off, third person, spectator): no per-block-entity work. The frame above is still pushed,
        // so RETURN stays paired.
        if (!com.predator.client.vision.PredatorVisionPostEffects.isRunning()) {
            return;
        }

        var classification = PredatorVisionClassification.nonLivingClassification();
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
    private void predator$popBackgroundForBlockEntity(
        BlockEntity blockEntity,
        float partialTicks,
        PoseStack poseStack,
        MultiBufferSource buffer,
        CallbackInfo ci
    ) {
        var stack = FRAME_STACK.get();

        if (stack.isEmpty()) {
            return;
        }

        var frame = stack.pop();
        var poppedLaneA = (frame & (1 << 0)) != 0;
        var poppedLaneB = (frame & (1 << 1)) != 0;

        if (!poppedLaneA && !poppedLaneB) {
            return;
        }

        com.predator.client.vision.VisionBatchFlush.flush(buffer);

        if (poppedLaneB) {
            BLibPostEffectFramework.popBackgroundEntityB();
        }

        if (poppedLaneA) {
            BLibPostEffectFramework.popBackgroundEntity();
        }
    }
}
