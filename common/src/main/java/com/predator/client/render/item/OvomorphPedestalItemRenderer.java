package com.predator.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.predator.client.render.block.OvomorphPedestalRenderer;

/**
 * Nov 10 - the ovomorph pedestal in the inventory, in hand and on the ground: its own model, shut, sized by the display
 * transforms in {@code models/item/ovomorph_pedestal.json}.
 */
public class OvomorphPedestalItemRenderer extends AzItemRenderer {

    public OvomorphPedestalItemRenderer() {
        super(
            AzItemRendererConfig.builder(stack -> OvomorphPedestalRenderer.GEO, stack -> OvomorphPedestalRenderer.TEXTURE)
                .useNewOffset(true)
                .setPrerenderEntry(context -> {
                    // The baked model is shared with placed pedestals, which may be mid-opening: draw this one shut.
                    OvomorphPedestalRenderer.pose(context.bakedModel(), 0.0F);
                    return context;
                })
                .build()
        );
    }
}
