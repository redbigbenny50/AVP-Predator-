package com.predator.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.predator.PredatorResources;
import com.predator.client.animation.item.HandCasterAnimator;
import net.minecraft.resources.ResourceLocation;

/**
 * The hand caster model with its idle and fire clips, placed by the display settings in models/item/hand_caster.json.
 * Keep useNewOffset(false): Blockbench's preview assumes BLib's 0.51-block upward shift, and dropping it draws every
 * view about 8 px low.
 */
public class HandCasterItemRenderer extends AzItemRenderer {

    public static final String NAME = "hand_caster";

    private static final ResourceLocation MODEL = PredatorResources.itemGeoModelLocation(NAME);

    private static final ResourceLocation TEXTURE = PredatorResources.itemTextureLocation(NAME);

    public HandCasterItemRenderer() {
        super(
            AzItemRendererConfig.builder(MODEL, TEXTURE)
                .useNewOffset(false)
                .setAnimatorProvider(HandCasterAnimator::new)
                .build()
        );
    }
}
