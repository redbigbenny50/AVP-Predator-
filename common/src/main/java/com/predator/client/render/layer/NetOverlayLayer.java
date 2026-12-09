package com.predator.client.render.layer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.PredatorResources;
import com.predator.client.net.ClientNetState;
import com.predator.client.render.net.NetTextureScale;
import com.predator.client.render.net.VillagerHatMeta;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

/**
 * Draws the net shrink-wrapped over any netted mob by re-rendering the mob's own model with the net texture, so it
 * follows the silhouette and animation.
 * <p>
 * UVs are scaled by {@link NetTextureScale} so the mesh is the same size on every texture sheet. The texture matrix is
 * GL state applied at draw time, so this batch is flushed while it is set, and the matrix is always reset afterwards or
 * every later entity's UVs would be scaled.
 */
public class NetOverlayLayer<T extends Entity, M extends EntityModel<T>> extends RenderLayer<T, M> {

    private static final ResourceLocation TEXTURE = PredatorResources.location("textures/entity/net_overlay.png");

    public NetOverlayLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffers,
        int packedLight,
        @NotNull T entity,
        float limbSwing,
        float limbSwingAmount,
        float partialTick,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        // This layer is on every living renderer, so the not-netted case must return at once.
        if (!ClientNetState.isNetted(entity.getId())) {
            return;
        }

        var scale = NetTextureScale.forEntity(entity, this::textureFor);
        // armorCutoutNoCull, not entityCutoutNoCull: like armour over skin, it uses view-offset layering and an equal
        // depth
        // test to sit exactly on the surface without z-fighting.
        var type = RenderType.armorCutoutNoCull(TEXTURE);
        var scaling = scale != 1.0F;

        if (scaling) {
            RenderSystem.setTextureMatrix(new Matrix4f().scale(scale, scale, 1.0F));
        }

        poseStack.pushPose();

        // No inflate: scaling the model moves faces in proportion to their distance from the origin, so small parts
        // lost the
        // depth test. The equal depth test needs coplanar geometry; the layering state handles separation.

        // The parent model is already posed this frame. Hat parts are geometry even when their texture is empty, so the
        // net
        // would draw them: villagers keep the hat only if their hat metadata says it is real; any other mob with a
        // {@code hat_rim} (witch, wandering trader) has the rim hidden.
        var hidden = entity instanceof net.minecraft.world.entity.npc.VillagerDataHolder
            ? VillagerHatMeta.hasHat(entity) ? java.util.List.<ModelPart>of() : hideHatParts(getParentModel(), true)
            : hideHatParts(getParentModel(), false);

        getParentModel().renderToBuffer(poseStack, buffers.getBuffer(type), packedLight, OverlayTexture.NO_OVERLAY, -1);
        restoreHatParts(hidden);

        poseStack.popPose();

        if (scaling) {
            if (buffers instanceof MultiBufferSource.BufferSource source) {
                source.endBatch(type);
            }

            RenderSystem.resetTextureMatrix();
        }
    }

    /** {@code getTextureLocation} is protected on the layer, so it is reached through a method reference. */
    private ResourceLocation textureFor(T entity) {
        return getTextureLocation(entity);
    }

    /**
     * Sets {@code hat_rim} - and, when {@code hatToo}, {@code hat} - (under {@code head}) invisible, and returns the
     * parts that were visible. A model without those parts is left alone.
     */
    private static java.util.List<ModelPart> hideHatParts(EntityModel<?> model, boolean hatToo) {
        if (!(model instanceof HierarchicalModel<?> hierarchical) || !hierarchical.root().hasChild("head")) {
            return java.util.List.of();
        }

        var head = hierarchical.root().getChild("head");
        var hidden = new java.util.ArrayList<ModelPart>(2);

        if (head.hasChild("hat")) {
            var hat = head.getChild("hat");

            if (hatToo) {
                hideIfVisible(hat, hidden);
            }

            if (hat.hasChild("hat_rim")) {
                hideIfVisible(hat.getChild("hat_rim"), hidden);
            }
        }

        return hidden;
    }

    private static void hideIfVisible(ModelPart part, java.util.List<ModelPart> hidden) {
        if (part.visible) {
            part.visible = false;
            hidden.add(part);
        }
    }

    private static void restoreHatParts(java.util.List<ModelPart> hidden) {
        for (var part : hidden) {
            part.visible = true;
        }
    }
}
