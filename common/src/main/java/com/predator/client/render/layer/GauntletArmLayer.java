package com.predator.client.render.layer;

import com.blib.internal.client.animation.AzAnimatorAccessor;
import com.blib.internal.client.render.item.AzItemArmRenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.common.gameplay.item.GauntletItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Draws the worn gauntlet on the player's real arm in third person, parented to the arm part like armour so it follows
 * every arm pose. The inverse of BLib's first-person rig-arm matrix ({@code AzItemArmRenderUtil}) places it exactly
 * where it sits on the first-person arm, with the clips' bone read live from the stack's animator.
 * {@code MixinItemInHandLayer_GauntletWorn} cancels the in-hand render so it is not drawn twice. A remote player's
 * first frame renders at zero scale only to create the animator.
 */
public class GauntletArmLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public GauntletArmLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffers,
        int packedLight,
        @NotNull AbstractClientPlayer player,
        float limbSwing,
        float limbSwingAmount,
        float partialTick,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        // Runs for every player every frame; the first check is one item lookup.
        var stack = GauntletItem.equipped(player);

        if (stack.isEmpty()) {
            return;
        }

        var arm = GauntletItem.arm(player);
        var left = arm == HumanoidArm.LEFT;
        var model = getParentModel();
        var part = left ? model.leftArm : model.rightArm;
        var rigBone = rigArmBone(stack, left);

        poseStack.pushPose();
        part.translateAndRotate(poseStack);

        if (rigBone == null) {
            // No animator yet (remote player, first frame). Render invisibly so BLib creates one.
            poseStack.scale(0.0F, 0.0F, 0.0F);
        } else {
            poseStack.mulPose(AzItemArmRenderUtil.rigArmMatrix(rigBone, left).invert());
        }

        // ItemRenderer.render shifts -0.5 on every axis and BLib's preRender adds +0.5 back on X and Z; cancel the
        // remaining -0.5 on Y so the geo's origin lands at the rig's origin, as in first person.
        poseStack.translate(0.0F, 0.5F, 0.0F);

        Minecraft.getInstance()
            .getItemRenderer()
            .renderStatic(
                player,
                stack,
                ItemDisplayContext.NONE,
                false,
                poseStack,
                buffers,
                player.level(),
                packedLight,
                OverlayTexture.NO_OVERLAY,
                player.getId()
            );

        poseStack.popPose();
    }

    /**
     * {@return the rig's {@code leftArm} / {@code rightArm} bone with this frame's animated values, or null if the
     * stack has no animator yet} Read from the stack's own cached animator (keyed by its {@code AZ_ID}), so every
     * client sees the same one the animation sync dispatches to.
     */
    private static com.blib.api.client.model.v1.AzBone rigArmBone(ItemStack stack, boolean left) {
        var animator = AzAnimatorAccessor.<UUID, ItemStack>getOrNull(stack);

        if (animator == null) {
            return null;
        }

        var baked = animator.context().boneCache().getBakedModel();

        if (baked == null) {
            return null;
        }

        return baked.getBoneOrNull(left ? "leftArm" : "rightArm");
    }
}
