package com.predator.client.render.block;

import com.blib.api.client.render.v1.block.AzBlockEntityRenderer;
import com.blib.api.client.render.v1.block.AzBlockEntityRendererConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.predator.PredatorResources;
import com.predator.common.gameplay.block.SkinnedCorpseBlock;
import com.predator.common.gameplay.block.entity.SkinnedCorpseBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the skinned corpse: a two-block standing body with its feet at the origin, posed before {@code super.render} so
 * every layer shares one transform. Hanging turns it upside down from the block above; lying tips it onto its back
 * centred on its block, 2 px up; floating raises the lying pose to the water's surface. All are yawed to the block's
 * {@code orientation}.
 */
public class SkinnedCorpseRenderer extends AzBlockEntityRenderer<SkinnedCorpseBlockEntity> {

    public static final String NAME = "skinned_corpse";

    private static final ResourceLocation GEO = PredatorResources.blockGeoModelLocation(NAME);

    private static final ResourceLocation TEX = PredatorResources.blockTextureLocation(NAME);

    /** Lying pose: how far the body is raised off the floor, in blocks. The model is 4 px deep. */
    public static float LYING_LIFT = 2.0F / 16.0F;

    /** Floating pose: the lying body raised so its front shows above a water source's surface (about 14 px up). */
    public static float FLOATING_LIFT = 13.0F / 16.0F;

    public SkinnedCorpseRenderer() {
        super(AzBlockEntityRendererConfig.<SkinnedCorpseBlockEntity>builder(GEO, TEX).build());
    }

    @Override
    public void render(
        @NotNull SkinnedCorpseBlockEntity entity,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource source,
        int packedLight,
        int packedOverlay
    ) {
        var state = entity.getBlockState();

        if (!state.hasProperty(SkinnedCorpseBlock.HANGING) || !state.hasProperty(SkinnedCorpseBlock.ORIENTATION)) {
            super.render(entity, partialTick, poseStack, source, packedLight, packedOverlay);
            return;
        }

        var yaw = -state.getValue(SkinnedCorpseBlock.ORIENTATION).toYRot();

        poseStack.pushPose();

        if (state.getValue(SkinnedCorpseBlock.HANGING)) {
            // Feet at the top of this block, body hanging down into the one below.
            poseStack.translate(0.5, 1.0, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
        } else {
            // On its back, centred on this block; at the surface when it floats.
            var floating = state.hasProperty(SkinnedCorpseBlock.FLOATING) && state.getValue(SkinnedCorpseBlock.FLOATING);
            poseStack.translate(0.5, floating ? FLOATING_LIFT : LYING_LIFT, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.translate(0.0, -1.0, 0.0);
        }

        // Cancel BLib's own +0.5/+0.5 bottom-centre translate so the pose above turns about the model's feet.
        poseStack.translate(-0.5, 0.0, -0.5);

        super.render(entity, partialTick, poseStack, source, packedLight, packedOverlay);
        poseStack.popPose();
    }
}
