package com.predator.mixin.vision;

import com.blib.api.client.posteffect.v1.BLibPostEffectFramework;
import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.client.vision.PredatorHeatMaterials;
import com.predator.client.vision.PredatorVisionClassification;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Background-flag push for entities the living-entity vision mixins do not cover (items, projectiles, minecarts,
 * paintings, and living entities drawn by another library's renderer). Without it they reach the gbuffer with
 * {@code mask.g = 0} and the shader draws them as foreground. RETURN pops what HEAD recorded pushing rather than
 * recomputing, since the transition can change mid-render and would unbalance BLib's lane depth.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class MixinEntityRenderDispatcher_VisionNonLivingBackground {

    private static final ThreadLocal<com.predator.client.vision.VisionFrameStack> FRAME_STACK =
        ThreadLocal.withInitial(com.predator.client.vision.VisionFrameStack::new);

    @Inject(method = "render", at = @At("HEAD"))
    private void predator$pushBackgroundForNonLiving(
        Entity entity,
        double x,
        double y,
        double z,
        float rotationYaw,
        float partialTicks,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        CallbackInfo ci
    ) {
        if (predator$handledElsewhere(entity)) {
            // Classified by the LivingEntityRenderer / AzEntityRenderer mixins instead. No frame pushed, so RETURN
            // bails too.
            return;
        }

        var frames = FRAME_STACK.get();
        frames.push();

        // Under a shader pack, bail for the pack's own passes but take part in BLib's classification pass, which draws
        // into
        // BLib's private framebuffer that the vision samples.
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

        // A living entity reaching here has a renderer neither vision mixin covers (e.g. Gigeresque's AzureLib
        // renderers),
        // so it is classified by its tags like any other mob rather than drawn as bright foreground.
        var classification = entity instanceof LivingEntity living
            ? PredatorVisionClassification.classify(living)
            : PredatorVisionClassification.nonLivingClassification();
        var pushLaneA = classification.isBackgroundUnderOld();
        var pushLaneB = classification.isBackgroundUnderNew();

        // Projectiles carry heat too (a ghast's fireball). Above the early return below, which most projectiles take.
        var materialId = PredatorHeatMaterials.materialIdFor(entity);

        if (materialId != 0) {
            // Flush like the lanes, or every projectile in a batch samples whichever id is current at flush.
            com.predator.client.vision.VisionBatchFlush.flush(buffer);

            BLibPostEffectFramework.pushMaterialId(materialId);
            frames.set(1 << 2);
        }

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

    /**
     * True for living entities the LivingEntityRenderer and BLib AzEntityRenderer vision mixins classify themselves.
     * Anything else, including living entities drawn by another library's renderer, is classified here. The renderer
     * does not change between HEAD and RETURN, so both sides agree.
     */
    @org.spongepowered.asm.mixin.Unique
    private boolean predator$handledElsewhere(Entity entity) {
        if (!(entity instanceof LivingEntity)) {
            return false;
        }

        var renderer = ((EntityRenderDispatcher) (Object) this).getRenderer(entity);

        return renderer instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?>
            || renderer instanceof com.blib.api.client.render.v1.entity.AzEntityRenderer<?>;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void predator$popBackgroundForNonLiving(
        Entity entity,
        double x,
        double y,
        double z,
        float rotationYaw,
        float partialTicks,
        PoseStack poseStack,
        MultiBufferSource buffer,
        int packedLight,
        CallbackInfo ci
    ) {
        if (predator$handledElsewhere(entity)) {
            return;
        }

        var stack = FRAME_STACK.get();

        if (stack.isEmpty()) {
            return;
        }

        var frame = stack.pop();
        var poppedLaneA = (frame & (1 << 0)) != 0;
        var poppedLaneB = (frame & (1 << 1)) != 0;

        if ((frame & (1 << 2)) != 0) {
            com.predator.client.vision.VisionBatchFlush.flush(buffer);

            BLibPostEffectFramework.popMaterialId();
        }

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
