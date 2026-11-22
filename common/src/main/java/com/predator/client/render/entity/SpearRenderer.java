package com.predator.client.render.entity;

import com.predator.PredatorResources;
import com.predator.common.gameplay.item.combistick.SpearItem;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/**
 * Nov 8 - a thrown worshipper spear: the combi stick's flight transform (tip along the motion, pulled back out of the
 * ground once stuck) with the spear's own model and texture, at full size.
 */
public class SpearRenderer extends CombiStickRenderer {

    public SpearRenderer(EntityRendererProvider.Context context, SpearItem.Kind kind) {
        super(context, PredatorResources.itemGeoModelLocation(kind.id()), PredatorResources.itemTextureLocation(kind.id()), 1.0F);
    }
}
