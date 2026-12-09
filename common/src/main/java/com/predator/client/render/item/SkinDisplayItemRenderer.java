package com.predator.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.client.render.block.DisplayRenderer;
import com.predator.client.render.block.StatueRenderer;
import com.predator.common.gameplay.statue.StatueKind;
import com.predator.common.gameplay.wright.display.SkinDisplayBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * A skin display as an item: its frame and the skin inside it, as the placed block shows them. The skin is painted at
 * draw time from the mob's vanilla texture, which no item model can hold. BLib has already applied the display
 * transform, so this draws in block-model space: the block's default state for the frame, then
 * {@link DisplayRenderer#drawSkin} at the placed block's offset. No AzureLib model is drawn.
 */
public class SkinDisplayItemRenderer extends AzItemRenderer {

    public SkinDisplayItemRenderer() {
        super(
            AzItemRendererConfig.builder(
                stack -> StatueRenderer.geo(StatueKind.GUARDIAN_STATUE),
                stack -> StatueRenderer.texture(StatueKind.GUARDIAN_STATUE, com.predator.common.gameplay.statue.StatueReplica.STONE)
            )
                .useNewOffset(true)
                .build()
        );
    }

    @Override
    public void renderByGui(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light) {
        draw(stack, pose, buffers, light);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light) {
        draw(stack, pose, buffers, light);
    }

    private static void draw(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof SkinDisplayBlock block)) {
            return;
        }

        Minecraft.getInstance()
            .getBlockRenderer()
            .renderSingleBlock(block.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);

        // The placed block's renderer moves to the origin block's centre (facing north needs no turn) before drawing.
        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        DisplayRenderer.drawSkin(block.skin(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
