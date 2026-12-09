package com.predator.client.render.entity.worshipper;

import com.blib.api.client.render.v1.entity.AzEntityRenderer;
import com.blib.api.client.render.v1.entity.AzEntityRendererConfig;
import com.predator.PredatorResources;
import com.predator.common.gameplay.entity.living.worshipper.WorshipperEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * The worshipper: the base body (pillager arms, blended skin, shared tunic), the job's outfit as a second model that
 * follows the body's bones, and whatever it holds.
 */
public class WorshipperRenderer extends AzEntityRenderer<WorshipperEntity> {

    private static final ResourceLocation MODEL = PredatorResources.location("geo/entity/worshipper/worshipper.geo.json");

    private static final ResourceLocation TEXTURE = PredatorResources.location("textures/entity/worshipper/worshipper.png");

    public WorshipperRenderer(EntityRendererProvider.Context context) {
        super(
            AzEntityRendererConfig.<WorshipperEntity>builder(MODEL, TEXTURE)
                .setAnimatorProvider(WorshipperAnimator::new)
                .addRenderLayer(new WorshipperOutfitLayer())
                .addRenderLayer(new WorshipperItemLayer())
                .build(),
            context
        );
    }
}
