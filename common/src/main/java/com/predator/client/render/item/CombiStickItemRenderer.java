package com.predator.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.predator.PredatorResources;
import com.predator.client.animation.item.CombiStickAnimator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Renders the combi stick with its open/loop/close animator. {@code useNewOffset(true)} drops the old 0.51-block
 * vertical shift that made it sit too high in hand.
 */
public class CombiStickItemRenderer extends AzItemRenderer {

    public static final String NAME = "combi_stick";

    private static final ResourceLocation MODEL = PredatorResources.itemGeoModelLocation(NAME);

    private static final ResourceLocation TEXTURE = PredatorResources.itemTextureLocation(NAME);

    // No setScale: the 75% is in the display transforms of models/item/combi_stick.json, and both would compound.
    // The thrown projectile's renderer has no display transforms, so it applies its own 0.75.

    public CombiStickItemRenderer() {
        super(
            AzItemRendererConfig.builder(MODEL, TEXTURE)
                .useNewOffset(true)
                .setAnimatorProvider(CombiStickAnimator::new)
                // Animate only in hand, like avp_human's guns. Animation state is per stack, so otherwise the
                // hotbar icon would show the extended or throwing pose too.
                .setShouldAnimateInContext(CombiStickItemRenderer::animatesInContext)
                .build()
        );
    }

    /** {@return whether this display context is one of the four in-hand renders} */
    private static boolean animatesInContext(ItemDisplayContext context) {
        return switch (context) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND ->
                true;
            default -> false;
        };
    }
}
