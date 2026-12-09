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

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Background-flag push for block entities (chests, signs, banners, beds and the like). Many of their renderers use
 * {@code rendertype_entity_*} types, which BLib's patcher classifies as entity, so without this the vision would show
 * them as warm foreground entities. RETURN pops by the frame HEAD recorded, since recomputing could mismatch and leak
 * BLib lane depth.
 */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class MixinBlockEntityRenderDispatcher_VisionBackground {

    private static final ThreadLocal<Deque<int[]>> FRAME_STACK = ThreadLocal.withInitial(ArrayDeque::new);

    @Inject(method = "render", at = @At("HEAD"))
    private void predator$pushBackgroundForBlockEntity(
        BlockEntity blockEntity,
        float partialTicks,
        PoseStack poseStack,
        MultiBufferSource buffer,
        CallbackInfo ci
    ) {
        var frame = new int[2];
        FRAME_STACK.get().push(frame);

        // Under a shader pack, skip the pack's own passes but take part in BLib's classification pass, which draws
        // into BLib's private framebuffer for the vision to sample.
        if (
            BLibPostEffectFramework.isShaderModActive()
                && !BLibPostEffectFramework.isClassificationPassActive()
        ) {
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
            frame[0] = 1;
        }

        if (pushLaneB) {
            BLibPostEffectFramework.pushBackgroundEntityB();
            frame[1] = 1;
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
        var poppedLaneA = frame[0] == 1;
        var poppedLaneB = frame[1] == 1;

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
