package com.predator.client.render.block;

import com.blib.api.client.model.v1.AzBakedModel;
import com.blib.api.client.render.v1.block.AzBlockEntityRenderer;
import com.blib.api.client.render.v1.block.AzBlockEntityRendererConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.predator.PredatorResources;
import com.predator.common.gameplay.pedestal.OvomorphPedestalBlock;
import com.predator.common.gameplay.pedestal.OvomorphPedestalBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the ovomorph pedestal from its centre block, and the real egg standing on its lift. A diagonal pedestal turns a
 * further 45 degrees. The lid halves and lift are posed every frame from the opening progress (the Blockbench
 * {@code open} timeline); BLib moves a bone by minus its X position, so the right half takes a negative X to slide out.
 */
public class OvomorphPedestalRenderer extends AzBlockEntityRenderer<OvomorphPedestalBlockEntity> {

    public static final ResourceLocation GEO = PredatorResources.blockGeoModelLocation("ovomorph_pedestal");

    public static final ResourceLocation TEXTURE = PredatorResources.blockTextureLocation("ovomorph_pedestal");

    public OvomorphPedestalRenderer() {
        super(
            AzBlockEntityRendererConfig.<OvomorphPedestalBlockEntity>builder(entity -> GEO, entity -> TEXTURE)
                .setPrerenderEntry(context -> {
                    pose(context.bakedModel(), context.animatable().progress(context.partialTick()));
                    return context;
                })
                .build()
        );
    }

    /**
     * Moves the lid halves and lift for a point in the opening. The baked model is shared by every pedestal, so this is
     * set for each one just before it is drawn.
     *
     * @param model    the pedestal's baked model
     * @param progress the opening progress, 0-48
     */
    public static void pose(AzBakedModel model, float progress) {
        if (model == null) {
            return;
        }

        var lift = OvomorphPedestalBlockEntity.lidLift(progress);
        var slide = OvomorphPedestalBlockEntity.lidSlide(progress);
        var right = model.getBoneOrNull("gLidRight");
        var left = model.getBoneOrNull("gLidLeft");
        var lifter = model.getBoneOrNull("gLift");

        if (right != null) {
            right.setPosX(-slide);
            right.setPosY(lift);
        }

        if (left != null) {
            left.setPosX(slide);
            left.setPosY(lift);
        }

        if (lifter != null) {
            lifter.setPosY(OvomorphPedestalBlockEntity.liftRise(progress));
        }
    }

    @Override
    public void render(
        @NotNull OvomorphPedestalBlockEntity entity,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource source,
        int packedLight,
        int packedOverlay
    ) {
        var state = entity.getBlockState();

        if (!state.hasProperty(OvomorphPedestalBlock.DIAGONAL)) {
            return;
        }

        poseStack.pushPose();

        if (state.getValue(OvomorphPedestalBlock.DIAGONAL)) {
            poseStack.translate(0.5D, 0.0D, 0.5D);
            poseStack.mulPose(Axis.YP.rotationDegrees(-45.0F));
            poseStack.translate(-0.5D, 0.0D, -0.5D);
        }

        super.render(entity, partialTick, poseStack, source, packedLight, packedOverlay);
        poseStack.popPose();

        // The egg stands on the lift, whichever way the pedestal faces.
        var egg = entity.displayEgg();

        if (egg != null) {
            var liftTop = OvomorphPedestalBlockEntity.LIFT_TOP_AT_REST_PX + OvomorphPedestalBlockEntity.liftRise(
                entity.progress(partialTick)
            );
            Minecraft.getInstance()
                .getEntityRenderDispatcher()
                .render(egg, 0.5D, liftTop / 16.0D, 0.5D, egg.getYRot(), partialTick, poseStack, source, packedLight);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull OvomorphPedestalBlockEntity entity) {
        // 1.5 blocks wide: keep it drawn while its centre block is off screen.
        return true;
    }

    /**
     * NeoForge's culling box (an interface default there, a plain method on Fabric): 1.5 blocks wide, with an egg
     * standing on top.
     */
    public net.minecraft.world.phys.AABB getRenderBoundingBox(OvomorphPedestalBlockEntity entity) {
        return new net.minecraft.world.phys.AABB(entity.getBlockPos()).inflate(1.0D, 0.0D, 1.0D).expandTowards(0.0D, 2.0D, 0.0D);
    }

    @Override
    public int getViewDistance() {
        return 64;
    }
}
