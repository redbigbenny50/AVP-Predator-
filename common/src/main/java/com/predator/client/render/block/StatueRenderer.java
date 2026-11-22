package com.predator.client.render.block;

import com.blib.api.client.render.v1.block.AzBlockEntityRenderer;
import com.blib.api.client.render.v1.block.AzBlockEntityRendererConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.PredatorResources;
import com.predator.common.gameplay.statue.StatueBlock;
import com.predator.common.gameplay.statue.StatueBlockEntity;
import com.predator.common.gameplay.statue.StatueKind;
import com.predator.common.gameplay.statue.StatueReplica;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 8 - draws a Mason statue from its origin part.
 * <ul>
 * <li>BLib's block renderer translates to the block's bottom centre and turns the model by FACING (checked in
 * {@code AzBlockEntityModelRenderer}); the statue models face NORTH like the skulls.</li>
 * <li>A 2x2 statue's origin is its front-left block, so it is moved half a block to the right and back - to the centre
 * of its four blocks - in world space first.</li>
 * <li>Mirrored: flipped across the statue's own left-right axis, which is world X when it faces north or south and
 * world Z when it faces east or west. ⚠ Drawn with no back-face culling, because a mirror reverses every face's winding
 * and a culled render type would show the statue inside out.</li>
 * <li>The parts carved at another scale (combi-sticks, the queen's head...) get their scale every frame from
 * {@link StatueKind#scales}; the model's cubes stay whole-numbered.</li>
 * </ul>
 */
public class StatueRenderer extends AzBlockEntityRenderer<StatueBlockEntity> {

    public StatueRenderer() {
        super(
            AzBlockEntityRendererConfig.<StatueBlockEntity>builder(
                entity -> geo(entity.kind()),
                entity -> texture(entity.kind(), entity.replica())
            )
                .setRenderType(entity -> RenderType.entityCutoutNoCull(texture(entity.kind(), entity.replica())))
                .setPrerenderEntry(context -> {
                    applyScales(context.bakedModel(), context.animatable().kind());
                    return context;
                })
                .build()
        );
    }

    public static ResourceLocation geo(StatueKind kind) {
        return PredatorResources.blockGeoModelLocation("statue/" + kind.id());
    }

    /** The stone texture, or for a weapon statue its iron or gold replica's. */
    public static ResourceLocation texture(StatueKind kind, StatueReplica replica) {
        var suffix = !kind.replicas() || replica == StatueReplica.STONE ? "" : "_" + replica.id();
        return PredatorResources.blockTextureLocation("statue/" + kind.id() + suffix);
    }

    public static void applyScales(com.blib.api.client.model.v1.AzBakedModel model, StatueKind kind) {
        if (model == null) {
            return;
        }

        kind.scales().forEach((name, scale) -> {
            var bone = model.getBoneOrNull(name);

            if (bone != null) {
                bone.setScaleX(scale);
                bone.setScaleY(scale);
                bone.setScaleZ(scale);
            }
        });
    }

    @Override
    public void render(
        @NotNull StatueBlockEntity entity,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource source,
        int packedLight,
        int packedOverlay
    ) {
        var state = entity.getBlockState();

        if (!state.hasProperty(StatueBlock.FACING)) {
            return;
        }

        var facing = state.getValue(StatueBlock.FACING);
        var right = StatueBlock.rightOf(facing);
        var back = facing.getOpposite();
        poseStack.pushPose();

        if (entity.kind().width() == 2) {
            poseStack.translate(0.5D * (right.getStepX() + back.getStepX()), 0.0D, 0.5D * (right.getStepZ() + back.getStepZ()));
        }

        // Nov 9 - a diagonal statue turns 45 degrees clockwise about its footprint's centre. Outside the mirror, so a
        // mirrored statue turns as a whole.
        if (state.getValue(StatueBlock.DIAGONAL)) {
            poseStack.translate(0.5D, 0.0D, 0.5D);
            poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-45.0F));
            poseStack.translate(-0.5D, 0.0D, -0.5D);
        }

        if (state.getValue(StatueBlock.MIRRORED)) {
            var alongX = facing.getAxis() == net.minecraft.core.Direction.Axis.Z;
            poseStack.translate(0.5D, 0.0D, 0.5D);
            poseStack.scale(alongX ? -1.0F : 1.0F, 1.0F, alongX ? 1.0F : -1.0F);
            poseStack.translate(-0.5D, 0.0D, -0.5D);
        }

        super.render(entity, partialTick, poseStack, source, packedLight, packedOverlay);
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull StatueBlockEntity entity) {
        // Up to four blocks tall and wider than its block: keep it drawn while its origin block is off screen.
        return true;
    }

    /**
     * Nov 8 perf - vanilla's 64 blocks. A statue drawn off screen is still drawn (it is tall), so the distance is what
     * bounds the cost of a statue-lined village.
     */
    @Override
    public int getViewDistance() {
        return 64;
    }
}
