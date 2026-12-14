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
 * Draws a Mason statue from its origin part. Models face north; BLib turns them by FACING. A 2x2 statue is first moved
 * to the centre of its four blocks. Mirrored statues flip across their own left-right axis and draw without back-face
 * culling, since a mirror reverses face winding. Parts carved at another scale get it each frame from
 * {@link StatueKind#scales}.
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

        // A diagonal statue turns 45 degrees clockwise about its footprint's centre, outside the mirror.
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
        // Several blocks tall and wider than its block: keep it drawn while its origin block is off screen.
        return true;
    }

    /**
     * NeoForge's culling box (an interface default there, a plain method on Fabric): the biggest statues reach about 8
     * blocks out and 9 up.
     */
    public net.minecraft.world.phys.AABB getRenderBoundingBox(StatueBlockEntity entity) {
        return new net.minecraft.world.phys.AABB(entity.getBlockPos()).inflate(8.0D, 1.0D, 8.0D).expandTowards(0.0D, 9.0D, 0.0D);
    }

    /** Vanilla's 64 blocks. Statues draw even off screen, so this distance is what bounds their cost. */
    @Override
    public int getViewDistance() {
        return 64;
    }
}
