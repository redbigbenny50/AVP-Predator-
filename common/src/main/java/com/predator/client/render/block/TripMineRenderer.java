package com.predator.client.render.block;

import com.blib.api.client.render.v1.block.AzBlockEntityRenderer;
import com.blib.api.client.render.v1.block.AzBlockEntityRendererConfig;
import com.blib.api.client.render.v1.layer.AzAutoGlowingLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.predator.PredatorResources;
import com.predator.common.gameplay.block.TripMineBlock;
import com.predator.common.gameplay.block.entity.TripMineBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Renders the trip mine geo, turned to sit on the surface it is mounted to. The geo is authored on the floor, and the
 * property is named {@code mount} so BLib's own {@code facing} rotation leaves it alone (see {@link TripMineBlock}).
 * The turn is applied here, before {@code super.render}, not in {@code preRenderEntry}: BLib runs that hook again for
 * each render layer on a pose that already has it, so layers would rotate twice. The six rotations match
 * {@code TripMineBlock.rotateFromUp}; change both or neither.
 */
public class TripMineRenderer extends AzBlockEntityRenderer<TripMineBlockEntity> {

    public static final String NAME = "trip_mine";

    private static final ResourceLocation GEO = PredatorResources.blockGeoModelLocation(NAME);

    private static final ResourceLocation TEX = PredatorResources.blockTextureLocation(NAME);

    public TripMineRenderer() {
        super(
            AzBlockEntityRendererConfig.<TripMineBlockEntity>builder(GEO, TEX)
                .addRenderLayer(new AzAutoGlowingLayer<>())
                .build()
        );
    }

    @Override
    public void render(
        @NotNull TripMineBlockEntity entity,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource source,
        int packedLight,
        int packedOverlay
    ) {
        poseStack.pushPose();
        rotateToMount(entity, poseStack);
        super.render(entity, partialTick, poseStack, source, packedLight, packedOverlay);
        poseStack.popPose();
    }

    private static void rotateToMount(TripMineBlockEntity entity, PoseStack poseStack) {
        var state = entity.getBlockState();

        if (!state.hasProperty(TripMineBlock.MOUNT)) {
            return;
        }

        poseStack.translate(0.5, 0.5, 0.5);

        switch (state.getValue(TripMineBlock.MOUNT)) {
            case DOWN -> poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
            case NORTH -> poseStack.mulPose(Axis.XN.rotationDegrees(90.0F));
            case SOUTH -> poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            case EAST -> poseStack.mulPose(Axis.ZN.rotationDegrees(90.0F));
            case WEST -> poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
            default -> {
                // UP: the authored pose.
            }
        }

        poseStack.translate(-0.5, -0.5, -0.5);
    }
}
