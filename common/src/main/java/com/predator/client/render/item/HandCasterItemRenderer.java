package com.predator.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.predator.PredatorResources;
import com.predator.client.animation.item.HandCasterAnimator;
import net.minecraft.resources.ResourceLocation;

/**
 * The hand caster model with its idle and fire clips, placed by the display settings in models/item/hand_caster.json.
 * Keep useNewOffset(false): Blockbench's preview assumes BLib's 0.51-block upward shift, and dropping it draws every
 * view about 8 px low.
 */
public class HandCasterItemRenderer extends AzItemRenderer {

    public static final String NAME = "hand_caster";

    private static final ResourceLocation MODEL = PredatorResources.itemGeoModelLocation(NAME);

    private static final ResourceLocation TEXTURE = PredatorResources.itemTextureLocation(NAME);

    public HandCasterItemRenderer() {
        super(
            AzItemRendererConfig.builder(MODEL, TEXTURE)
                .useNewOffset(false)
                .setAnimatorProvider(HandCasterAnimator::new)
                .setModelRenderer(
                    (pipeline, layer) -> new BarrelTrackingModelRenderer(
                        (com.blib.api.client.render.v1.item.pipeline.AzItemRendererPipeline) pipeline,
                        layer
                    )
                )
                .build()
        );
    }

    /**
     * The tip of the barrel: the top of gBarrel's main cube, in model space. Geo (-0.007, 7.899, -0.392) px — BLib
     * bakes a geo's X negated and works in blocks, so (+0.007, 7.899, -0.392) / 16.
     */
    private static final org.joml.Vector3f BARREL_TIP = new org.joml.Vector3f(0.007F / 16.0F, 7.899F / 16.0F, -0.392F / 16.0F);

    /**
     * Finds the barrel tip's world position every frame for the local player's own caster, so particles and shots start
     * there. BLib tracks item bones relative to where the item began drawing; first person then turns the point by the
     * camera's rotation, third person just offsets it by the camera position.
     */
    private static final class BarrelTrackingModelRenderer extends com.blib.api.client.render.v1.item.model.AzItemModelRenderer {

        BarrelTrackingModelRenderer(
            com.blib.api.client.render.v1.item.pipeline.AzItemRendererPipeline pipeline,
            com.blib.api.client.render.v1.AzLayerRenderer<java.util.UUID, net.minecraft.world.item.ItemStack> layer
        ) {
            super(pipeline, layer);
        }

        @Override
        public void renderRecursively(
            com.blib.api.client.render.v1.AzRendererPipelineContext<java.util.UUID, net.minecraft.world.item.ItemStack> context,
            com.blib.api.client.model.v1.AzBone bone,
            boolean isReRender
        ) {
            var barrel = "gBarrel".equals(bone.getName());

            if (barrel && !bone.isTrackingMatrices()) {
                bone.setTrackingMatrices(true);
            }

            super.renderRecursively(context, bone, isReRender);

            if (!barrel || isReRender) {
                return;
            }

            var minecraft = net.minecraft.client.Minecraft.getInstance();

            // Don't check context.currentEntity(): BLib never sets it on the item pipeline, so the tip would never be
            // reported. The transform type below identifies the holder's own view instead.
            if (minecraft.player == null || minecraft.level == null) {
                return;
            }

            var type = ((com.blib.api.client.render.v1.item.pipeline.AzItemRendererPipelineContext) context).getTransformType();
            var firstPerson = type == net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                || type == net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
            var thirdPerson = type == net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                || type == net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_LEFT_HAND;

            if (!firstPerson && !thirdPerson) {
                return;
            }

            var pose = new org.joml.Matrix4f(itemRendererPipeline.getItemRenderTranslations()).mul(bone.getLocalSpaceMatrix());
            var tip = pose.transformPosition(new org.joml.Vector3f(BARREL_TIP.x, BARREL_TIP.y, BARREL_TIP.z));
            var camera = minecraft.gameRenderer.getMainCamera();

            if (firstPerson) {
                camera.rotation().transform(tip);
            }

            com.predator.client.handcaster.HandCasterClient.setBarrelTip(camera.getPosition().add(tip.x(), tip.y(), tip.z()));
        }
    }
}
