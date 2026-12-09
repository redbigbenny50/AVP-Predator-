package com.predator.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.predator.PredatorResources;

/**
 * Renders the worshipper shields from their own geo models. {@code useNewOffset(true)} keeps the posed display values
 * as authored; they share the drone head shield's model frame, so its held and blocking displays carry over.
 */
public class WorshipperShieldItemRenderer extends AzItemRenderer {

    public WorshipperShieldItemRenderer(String name) {
        super(
            AzItemRendererConfig.builder(PredatorResources.itemGeoModelLocation(name), PredatorResources.itemTextureLocation(name))
                .setScale(1.0F)
                .useNewOffset(true)
                .build()
        );
    }
}
