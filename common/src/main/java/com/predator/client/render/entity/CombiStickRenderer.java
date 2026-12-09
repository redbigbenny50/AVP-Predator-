package com.predator.client.render.entity;

import com.blib.api.client.render.v1.entity.AzEntityRenderer;
import com.blib.api.client.render.v1.entity.AzEntityRendererConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.predator.PredatorResources;
import com.predator.common.gameplay.entity.projectile.CombiStickProjectile;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/**
 * Renders the thrown combi stick. Az only applies {@code YP(180 - yaw)} to a non-living entity and the model points
 * along +Y, so the pitch is applied here: {@code YP(90 + yaw) * ZP(90 - pitch)} aims +Y along the flight. The trident's
 * transform does not fit this model. The last rotation cancels Az's yaw; without it the spear corkscrews in flight.
 */
public class CombiStickRenderer extends AzEntityRenderer<CombiStickProjectile> {

    private static final String NAME = "combi_stick";

    private static final ResourceLocation MODEL = PredatorResources.itemGeoModelLocation(NAME);

    private static final ResourceLocation TEXTURE = PredatorResources.itemTextureLocation(NAME);

    /**
     * Drawn at 75%: the model runs 65 units along Y, over four blocks at full size. The held item renderer has its own
     * scale; keep the two in step.
     */
    private static final float SCALE = 0.75F;

    /** How far back along its own shaft a landed spear is drawn, in blocks. */
    private static final float STUCK_PULL_OUT = 0.6F;

    public CombiStickRenderer(EntityRendererProvider.Context context) {
        this(context, MODEL, TEXTURE, SCALE);
    }

    /** For a thrown worshipper spear: its own model, texture and scale, with the combi stick's flight transform. */
    protected CombiStickRenderer(EntityRendererProvider.Context context, ResourceLocation model, ResourceLocation texture, float scale) {
        super(
            AzEntityRendererConfig.<CombiStickProjectile>builder(model, texture)
                .setShadowRadius(0.0F)
                .setScale(scale)
                .build(),
            context
        );
    }

    @Override
    public void render(
        @NotNull CombiStickProjectile entity,
        float entityYaw,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffer,
        int packedLight
    ) {
        var yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        var pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());

        // The cancellation must use the raw yaw: Az applies YP(180 - getYRot()) with no interpolation, so cancelling
        // with the lerped yaw leaves a roll whenever the spear is turning.
        var rawYaw = entity.getYRot();

        poseStack.pushPose();

        // Solved against the arrow's forward (sin y cos p, sin p, cos y cos p), which AbstractArrow derives from its
        // motion - not the player's view vector, which has the opposite sign on X and Y.
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F + yaw));
        poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F - pitch));

        // Cancels Az's own YP(180 - yaw) so the shaft doesn't roll with the throw direction. Looks redundant, is not.
        poseStack.mulPose(Axis.YP.rotationDegrees(rawYaw - 180.0F));

        // Once stuck, pull the long shaft back out along its own +Y so it doesn't sink deep into the block. Only while
        // stuck: in flight it would draw the spear behind where it really is.
        if (entity.isStuckInGround()) {
            poseStack.translate(0.0F, -STUCK_PULL_OUT, 0.0F);
        }

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);

        poseStack.popPose();
    }
}
