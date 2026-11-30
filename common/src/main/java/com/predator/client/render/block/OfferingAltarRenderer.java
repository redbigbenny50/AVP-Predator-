package com.predator.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.predator.common.gameplay.wright.piece.OfferingAltarBlockEntity;
import com.predator.common.gameplay.wright.piece.WrightPieceBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 29 - the skull offered on an Offering Altar, sitting on its top slab (16 px) between the five small posts and
 * facing the altar's front, drawn as an item frame draws one (FIXED, half size).
 * <p>
 * The turn matches the block model: blockstate y 90 / 180 / 270 for east / south / west is a clockwise turn seen from
 * above, i.e. Y rotation -90 / -180 / -270 here (as the hearth renderer).
 */
public class OfferingAltarRenderer implements BlockEntityRenderer<OfferingAltarBlockEntity> {

    @Override
    public void render(
        @NotNull OfferingAltarBlockEntity altar,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffers,
        int light,
        int overlay
    ) {
        var stack = altar.offering();
        var level = altar.getLevel();
        var state = altar.getBlockState();

        if (stack.isEmpty() || level == null || !state.hasProperty(WrightPieceBlock.FACING)) {
            return;
        }

        var turn = switch (state.getValue(WrightPieceBlock.FACING)) {
            case EAST -> -90.0F;
            case SOUTH -> -180.0F;
            case WEST -> -270.0F;
            default -> 0.0F;
        };

        poseStack.pushPose();
        poseStack.translate(0.5D, 1.25D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(turn));
        poseStack.scale(0.5F, 0.5F, 0.5F);
        Minecraft.getInstance()
            .getItemRenderer()
            .renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, poseStack, buffers, level, (int) altar.getBlockPos().asLong());
        poseStack.popPose();
    }
}
