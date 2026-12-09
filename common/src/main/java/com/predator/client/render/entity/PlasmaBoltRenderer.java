package com.predator.client.render.entity;

import com.blib.api.client.render.v1.entity.AzEntityRenderer;
import com.blib.api.client.render.v1.entity.AzEntityRendererConfig;
import com.predator.PredatorResources;
import com.predator.client.animation.entity.PlasmaBoltAnimator;
import com.predator.common.gameplay.entity.projectile.PlasmaBoltProjectile;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the plasma bolt: the X of planes with the cube tip at the front. The animator is needed: {@code bolt.fire}
 * carries the model's 0.3 scale and {@code gBolt} Y offset. The emissive render type is built lazily, never in a static
 * initialiser: on Fabric the class loads before the render system is up.
 */
public class PlasmaBoltRenderer extends AzEntityRenderer<PlasmaBoltProjectile> {

    private static final String NAME = "plasma_bolt";

    private static final ResourceLocation MODEL = PredatorResources.entityGeoModelLocation(NAME);

    private static final ResourceLocation TEXTURE = PredatorResources.entityTextureLocation(NAME);

    private static RenderType emissive;

    public PlasmaBoltRenderer(EntityRendererProvider.Context context) {
        super(
            AzEntityRendererConfig.<PlasmaBoltProjectile>builder(MODEL, TEXTURE)
                .setRenderType(bolt -> emissiveType())
                .setAnimatorProvider(PlasmaBoltAnimator::new)
                .setShadowRadius(0.0F)
                .setModelRenderer(
                    (pipeline, layer) -> new BoltModelRenderer(
                        (com.blib.api.client.render.v1.entity.pipeline.AzEntityRendererPipeline<PlasmaBoltProjectile>) pipeline,
                        layer
                    )
                )
                .build(),
            context
        );
    }

    /** Full-bright and translucent, so the bolt lights itself in a dark cave and the plane edges blend. */
    private static RenderType emissiveType() {
        if (emissive == null) {
            emissive = RenderType.entityTranslucentEmissive(TEXTURE);
        }

        return emissive;
    }

    /** Visual size multiplier; the hitbox is unchanged. The yautja's shoulder caster fires the same bolt. */
    public static float BOLT_SCALE = 1.3F;

    private static final class BoltModelRenderer extends com.blib.api.client.render.v1.entity.model.AzEntityModelRenderer<PlasmaBoltProjectile> {

        BoltModelRenderer(
            com.blib.api.client.render.v1.entity.pipeline.AzEntityRendererPipeline<PlasmaBoltProjectile> pipeline,
            com.blib.api.client.render.v1.AzLayerRenderer<java.util.UUID, PlasmaBoltProjectile> layer
        ) {
            super(pipeline, layer);
        }

        @Override
        protected void applyRotations(
            PlasmaBoltProjectile bolt,
            com.mojang.blaze3d.vertex.PoseStack poseStack,
            float ageInTicks,
            float rotationYaw,
            float partialTick,
            float nativeScale
        ) {
            var yaw = net.minecraft.util.Mth.rotLerp(partialTick, bolt.yRotO, bolt.getYRot());
            var pitch = net.minecraft.util.Mth.lerp(partialTick, bolt.xRotO, bolt.getXRot());

            poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw));
            poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-pitch));
            // BLib turns models the living-entity way (180 - yaw, no pitch), which is wrong for a projectile's atan2
            // yaw and
            // left diagonal shots sideways. For a +Z nose, YP(yaw) then XP(-pitch) points it along the flight path.
            poseStack.scale(BOLT_SCALE, BOLT_SCALE, BOLT_SCALE);
        }
    }
}
