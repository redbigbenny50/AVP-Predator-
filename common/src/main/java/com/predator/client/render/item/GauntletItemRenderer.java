package com.predator.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.predator.PredatorResources;
import com.predator.client.animation.item.GauntletAnimator;
import com.predator.client.render.layer.GauntletDestructLightningLayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Renders the wrist gauntlet, always from gauntlet_player.geo.
 * <p>
 * Don't swap models per view: once a bone cache exists, {@code AzProvider.provideBakedModel} ignores the model
 * location, so whichever model the hotbar cached first wins. {@link GauntletAnimator} hides the arm bones outside first
 * person instead. {@code useNewOffset(true)} matches every other item renderer here.
 */
public class GauntletItemRenderer extends AzItemRenderer {

    public static final String NAME = "gauntlet";

    private static final ResourceLocation MODEL = PredatorResources.itemGeoModelLocation("gauntlet_player");

    private static final ResourceLocation TEXTURE = PredatorResources.itemTextureLocation(NAME);

    /**
     * Whether the pass being drawn is a first-person hand, for {@link GauntletAnimator}, which cannot see the display
     * context; the arm bones only exist in first person.
     */
    private static final ThreadLocal<Boolean> FIRST_PERSON = ThreadLocal.withInitial(() -> false);

    /** {@return whether the pass currently being drawn is a first-person hand} */
    public static boolean isFirstPersonPass() {
        return FIRST_PERSON.get();
    }

    public GauntletItemRenderer() {
        super(
            AzItemRendererConfig.builder(MODEL, TEXTURE)
                .useNewOffset(true)
                .addRenderLayer(new GauntletDestructLightningLayer())
                .setAnimatorProvider(GauntletAnimator::new)
                // No animation in GUI / fixed / ground / head: the ready loop's root offset that puts the gauntlet on
                // the arm would
                // shove the icon into a corner. Hand contexts and NONE keep animating; NONE is what GauntletArmLayer
                // draws through.
                .setShouldAnimateInContext(
                    context -> context != ItemDisplayContext.GUI
                        && context != ItemDisplayContext.FIXED
                        && context != ItemDisplayContext.GROUND
                        && context != ItemDisplayContext.HEAD
                )
                .build()
        );
    }

    @Override
    public void renderByItem(
        ItemStack stack,
        ItemDisplayContext transformType,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource source,
        int packedLight
    ) {
        // Set before super, since the animator reads it inside; cleared in a finally so a throw cannot leak
        // first-person
        // into the next item drawn.
        var firstPerson = transformType == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
            || transformType == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;

        FIRST_PERSON.set(firstPerson);

        try {
            // No offset cancelling: an equipped (offhand) gauntlet gets the ready clip, whose root offset puts it on
            // the arm;
            // an unequipped one plays no clip and renders as a plain held item (GauntletItem.inventoryTick).
            super.renderByItem(stack, transformType, poseStack, source, packedLight);
        } finally {
            FIRST_PERSON.set(false);
        }
    }
}
