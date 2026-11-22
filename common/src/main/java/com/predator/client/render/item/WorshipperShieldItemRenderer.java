package com.predator.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.predator.PredatorResources;

/**
 * Nov 8 - the worshipper shields in hand: their own Blockbench model on AzItemRenderer (the standing rule for every new
 * item), {@code useNewOffset(true)} so the posed display values land as authored. Both share the drone head shield's
 * model frame, so the held/blocking displays posed for it carry over.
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
