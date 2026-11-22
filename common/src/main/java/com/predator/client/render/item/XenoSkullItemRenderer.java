package com.predator.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.predator.client.render.block.XenoSkullRenderer;
import com.predator.common.gameplay.wright.skull.XenoSkullItem;

/**
 * The skull item in hand, on the ground and in the GUI: the same head model as the placed skull. Per-caste display
 * transforms (scale and centring) live in each {@code models/item/<caste>_skull.json}.
 */
public class XenoSkullItemRenderer extends AzItemRenderer {

    public XenoSkullItemRenderer() {
        super(
            AzItemRendererConfig.builder(
                stack -> XenoSkullRenderer.geo(stack.getItem() instanceof XenoSkullItem skull ? skull.caste() : null),
                stack -> XenoSkullRenderer.texture(stack.getItem() instanceof XenoSkullItem skull ? skull.caste() : null)
            ).useNewOffset(true).build()
        );
    }
}
