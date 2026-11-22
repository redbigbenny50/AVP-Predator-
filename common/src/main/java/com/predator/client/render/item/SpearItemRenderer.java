package com.predator.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.predator.PredatorResources;
import com.predator.common.gameplay.item.combistick.SpearItem;

/**
 * Nov 8 - the worshipper spears in hand: their own Blockbench model, no animations (a spear has nothing to extend).
 * Placed by {@code models/item/<spear>.json}, which copies the combi stick's display values so the stab and throw poses
 * line up the same way.
 */
public class SpearItemRenderer extends AzItemRenderer {

    public SpearItemRenderer(SpearItem.Kind kind) {
        super(
            AzItemRendererConfig.builder(
                PredatorResources.itemGeoModelLocation(kind.id()),
                PredatorResources.itemTextureLocation(kind.id())
            )
                .useNewOffset(true)
                .build()
        );
    }
}
