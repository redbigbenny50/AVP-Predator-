package com.predator.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.predator.client.render.block.StatueRenderer;
import com.predator.common.gameplay.statue.StatueItem;
import com.predator.common.gameplay.statue.StatueKind;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemStack;

/**
 * Nov 8 - a Mason statue in the inventory, in hand and on the ground: the statue's own model (a flat 16px icon could
 * not read at that size), sized per statue by the display transforms in {@code models/item/<statue>.json}.
 */
public class StatueItemRenderer extends AzItemRenderer {

    public StatueItemRenderer() {
        super(
            AzItemRendererConfig.builder(
                stack -> StatueRenderer.geo(kind(stack)),
                stack -> StatueRenderer.texture(kind(stack), StatueItem.replica(stack))
            )
                .useNewOffset(true)
                .setRenderType(stack -> RenderType.entityCutoutNoCull(StatueRenderer.texture(kind(stack), StatueItem.replica(stack))))
                .setPrerenderEntry(context -> {
                    StatueRenderer.applyScales(context.bakedModel(), kind(context.animatable()));
                    return context;
                })
                .build()
        );
    }

    private static StatueKind kind(ItemStack stack) {
        return stack.getItem() instanceof StatueItem statue ? statue.kind() : StatueKind.GUARDIAN_STATUE;
    }
}
