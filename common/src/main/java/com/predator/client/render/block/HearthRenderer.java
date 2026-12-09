package com.predator.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.predator.common.gameplay.wright.piece.HearthBlockEntity;
import com.predator.common.gameplay.wright.piece.WrightPieceBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the food on a hearth: up to four items turning under the clay hearth's spit like a rotisserie, or up to two
 * lying flat on the mantel's grate. Positions are in the north-facing model frame; blockstate y 90/180/270 (clockwise
 * from above) is Y rotation -90/-180/-270 here.
 */
public class HearthRenderer implements BlockEntityRenderer<HearthBlockEntity> {

    /** Spit spots: x along the bar, then y and z of the bar's underside centre (px). */
    private static final float[][] SPIT = { { 3.5F, 14.2F, 7.5F }, { 6.5F, 14.2F, 7.5F }, { 9.5F, 14.2F, 7.5F }, { 12.5F, 14.2F, 7.5F } };

    /** Grate spots (px). */
    private static final float[][] GRATE = { { 6.5F, 2.2F, 10.5F }, { 9.5F, 2.2F, 10.5F } };

    @Override
    public void render(
        @NotNull HearthBlockEntity hearth,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffers,
        int light,
        int overlay
    ) {
        var state = hearth.getBlockState();
        var level = hearth.getLevel();

        if (level == null || !state.hasProperty(WrightPieceBlock.FACING)) {
            return;
        }

        var spit = hearth.slots() == 4;
        var spots = spit ? SPIT : GRATE;
        var turn = switch (state.getValue(WrightPieceBlock.FACING)) {
            case EAST -> -90.0F;
            case SOUTH -> -180.0F;
            case WEST -> -270.0F;
            default -> 0.0F;
        };
        var items = hearth.items();
        var seed = (int) hearth.getBlockPos().asLong();

        for (int slot = 0; slot < Math.min(spots.length, items.size()); slot++) {
            var stack = items.get(slot);

            if (stack.isEmpty()) {
                continue;
            }

            var spot = spots[slot];
            poseStack.pushPose();
            poseStack.translate(0.5D, 0.0D, 0.5D);
            poseStack.mulPose(Axis.YP.rotationDegrees(turn));
            poseStack.translate(spot[0] / 16.0D - 0.5D, spot[1] / 16.0D, spot[2] / 16.0D - 0.5D);

            if (spit) {
                // Across the bar, turning a full circle over its cooking time.
                poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
                poseStack.mulPose(Axis.ZP.rotationDegrees(hearth.progress(slot) * 360.0F));
            } else {
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            }

            poseStack.scale(0.375F, 0.375F, 0.375F);
            Minecraft.getInstance()
                .getItemRenderer()
                .renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, poseStack, buffers, level, seed + slot);
            poseStack.popPose();
        }
    }
}
