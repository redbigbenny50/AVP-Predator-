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
 * Nov 8 - a skin display as an item: its frame AND the skin inside it, exactly as the placed block shows them.
 * <p>
 * The skin is painted at draw time from the mob's own vanilla texture (so resource packs change it), which no item
 * model can hold, so a plain item model only ever showed the empty frame. BLib calls {@link #renderByGui} and
 * {@link #renderByItem} where vanilla would call the built-in item renderer: the item model's display transform and
 * vanilla's half-block shift are already applied, so this draws in ordinary block-model space. The frame is the block's
 * own default state (facing north, origin part, which carries the whole frame); the skin is drawn by the block
 * renderer's own {@link DisplayRenderer#drawSkin}, at the same offset the placed block uses.
 * <p>
 * No AzureLib model is drawn: the config only satisfies AzItemRenderer's constructor.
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
