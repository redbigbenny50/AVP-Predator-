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
 * Nov 8 - the job's outfit, worn over the body: [stated] like the colonists, the profession is clothing nobody can
 * take.
 * <p>
 * Drawn with BLib's {@code reRenderWithBakedModel}: the outfit model shares the body's bone names, so every shared bone
 * copies the body's animated pose - the outfit walks, swings and stabs with it without a second animator. The mask's
 * cubes live in the outfit's {@code gMask} bone, hidden while the mask is broken (a facehugger broke it; a new one
 * grows back after a day).
 * </p>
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

        // A broken mask: the same outfit without its mask bones (outfit_<x>_bare). ⚠ It must be a separate model, not a
        // hidden bone: BLib poses each overlay on a per-entity deep copy made once, so hiding a bone on the shared
        // template would never reach it.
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
