package com.predator.client.render.net;

import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.mojang.blaze3d.systems.RenderSystem;
import com.predator.PredatorResources;
import com.predator.client.net.ClientNetState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;

import java.util.function.Function;

/**
 * The capture-net overlay for BLib-rendered geometry: same texture, render type and UV-density rule as
 * {@code NetOverlayLayer}, re-drawn through the pipeline's own {@code reRender}. For an armour renderer the netted
 * entity is the wearer, so a netted yautja's armour is netted with it.
 */
public final class AzNetOverlay {

    private static final ResourceLocation TEXTURE = PredatorResources.location("textures/entity/net_overlay.png");

    private AzNetOverlay() {
        throw new UnsupportedOperationException();
    }

    public static <K, T> void render(AzRendererPipelineContext<K, T> context) {
        var target = context.animatable() instanceof Entity entity ? entity : context.currentEntity();

        // Set lookup first: this runs for every Az render.
        if (target == null || !ClientNetState.isNetted(target.getId())) {
            return;
        }

        var pipeline = context.rendererPipeline();
        var baseTexture = pipeline.config().textureLocation(context.currentEntity(), context.animatable());
        var scale = NetTextureScale.forEntity(baseTexture, Function.identity());
        var type = RenderType.armorCutoutNoCull(TEXTURE);
        var scaling = scale != 1.0F;

        if (scaling) {
            RenderSystem.setTextureMatrix(new Matrix4f().scale(scale, scale, 1.0F));
        }

        // Save and restore the context's render type: BLib draws held items during the model pass from the context's
        // type,
        // and the context outlives the frame, so the net would leak onto held items.
        var previousType = context.renderType();
        var previousConsumer = context.vertexConsumer();
        var previousSkipFlatCubes = context.skipFlatCubes();

        // Drawn over solid cubes only; single-plane spines, fins and tubes stay bare.
        context.setRenderType(type);
        context.setVertexConsumer(context.multiBufferSource().getBuffer(type));
        context.setSkipFlatCubes(true);
        pipeline.reRender(context);
        context.setSkipFlatCubes(previousSkipFlatCubes);
        context.setRenderType(previousType);
        context.setVertexConsumer(previousConsumer);

        if (scaling) {
            if (context.multiBufferSource() instanceof MultiBufferSource.BufferSource source) {
                source.endBatch(type);
            }

            RenderSystem.resetTextureMatrix();
        }
    }
}
