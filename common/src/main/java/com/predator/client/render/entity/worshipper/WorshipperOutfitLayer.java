package com.predator.client.render.entity.worshipper;

import com.blib.api.client.model.v1.AzBone;
import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.blib.api.client.render.v1.layer.AzRenderLayer;
import com.blib.internal.client.model.AzBakedModelCache;
import com.predator.PredatorResources;
import com.predator.common.gameplay.entity.living.worshipper.WorshipperEntity;
import net.minecraft.client.renderer.RenderType;

import java.util.UUID;

/**
 * The worshipper job's outfit, worn over the body and never removable. Drawn with {@code reRenderWithBakedModel}: the
 * outfit shares the body's bone names, so it follows the body's animated pose without a second animator.
 */
public class WorshipperOutfitLayer implements AzRenderLayer<UUID, WorshipperEntity> {

    @Override
    public void preRender(AzRendererPipelineContext<UUID, WorshipperEntity> context) {}

    @Override
    public void render(AzRendererPipelineContext<UUID, WorshipperEntity> context) {
        var worshipper = context.animatable();
        var job = worshipper.getJob();

        if (job.outfitModel() == null || worshipper.isInvisible()) {
            return;
        }

        // A broken mask uses a separate model (outfit_<x>_bare), not a hidden bone: BLib poses overlays on a per-entity
        // copy, so hiding a bone on the shared template would never reach it.
        var bare = worshipper.isMaskBroken() && job.masked() ? "_bare" : "";
        var model = AzBakedModelCache.getInstance()
            .getOrNull(PredatorResources.location("geo/entity/worshipper/outfit_" + job.outfitModel() + bare + ".geo.json"));

        if (model == null) {
            return;
        }

        var texture = PredatorResources.location("textures/entity/worshipper/outfit_" + job.outfitTexture() + ".png");
        context.setRenderColor(-1);
        context.setVertexConsumer(context.multiBufferSource().getBuffer(RenderType.entityCutoutNoCull(texture)));
        reRenderWithBakedModel(context, model);
    }

    @Override
    public void renderForBone(AzRendererPipelineContext<UUID, WorshipperEntity> context, AzBone bone) {}

    @Override
    public boolean sortsTranslucency() {
        return false;
    }
}
