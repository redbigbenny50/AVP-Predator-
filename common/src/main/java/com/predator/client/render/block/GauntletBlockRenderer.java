package com.predator.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.common.gameplay.block.entity.GauntletBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the placed gauntlet as the item in its GROUND pose through the normal item pipeline, so the armed lightning
 * layer renders on it as it does in a hand.
 */
public class GauntletBlockRenderer implements BlockEntityRenderer<GauntletBlockEntity> {

    /** Height of the item origin above the block floor, in blocks. Non-final so it can be tuned with hot-swap. */
    public static float BLOCK_LIFT = 0.15F;

    @Override
    public void render(
        @NotNull GauntletBlockEntity entity,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffers,
        int packedLight,
        int packedOverlay
    ) {
        var stack = entity.getGauntlet();

        if (stack.isEmpty()) {
            return;
        }

        poseStack.pushPose();
        // The geo is centred on the item origin, so half sits below y=0 in the GROUND pose; lift it to rest on the
        // surface.
        poseStack.translate(0.5, BLOCK_LIFT, 0.5);
        Minecraft.getInstance()
            .getItemRenderer()
            .renderStatic(
                stack,
                ItemDisplayContext.GROUND,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                buffers,
                entity.getLevel(),
                (int) entity.getBlockPos().asLong()
            );
        poseStack.popPose();
    }
}
