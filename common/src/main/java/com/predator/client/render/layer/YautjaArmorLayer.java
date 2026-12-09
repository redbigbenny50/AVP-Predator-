package com.predator.client.render.layer;

import com.blib.api.client.model.v1.AzBone;
import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.blib.api.client.render.v1.layer.AzRenderLayer;
import com.predator.PredatorResources;
import com.predator.client.cloak.PredatorCloakRendering;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaArmorVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

public class YautjaArmorLayer<T extends Yautja> implements AzRenderLayer<UUID, T> {

    /** The armour texture for a variant; never hardcode one sheet, or every yautja wears the same set. */
    public static ResourceLocation armorTexture(YautjaArmorVariant variant) {
        return PredatorResources.entityTextureLocation(variant.texture());
    }

    /** Render types per variant, resolved on first draw then cached. */
    private static final Map<YautjaArmorVariant, RenderType> CUTOUT_BY_VARIANT = new EnumMap<>(YautjaArmorVariant.class);

    private static final Map<YautjaArmorVariant, RenderType> TRANSLUCENT_BY_VARIANT = new EnumMap<>(YautjaArmorVariant.class);

    private static final int FALLBACK_COLOR = -1;

    @Override
    public void preRender(AzRendererPipelineContext<UUID, T> context) {}

    @Override
    public void render(AzRendererPipelineContext<UUID, T> context) {
        var localPlayer = Minecraft.getInstance().player;

        if (localPlayer == null) {
            return;
        }

        var animatable = context.animatable();
        var renderPipeline = context.rendererPipeline();

        var isInvisible = animatable.isInvisible();
        // Read fresh each frame, so a yautja that changes variant doesn't keep drawing the set it spawned in.
        var armorVariant = animatable.getArmorVariant();
        var renderType = isInvisible
            ? TRANSLUCENT_BY_VARIANT.computeIfAbsent(armorVariant, v -> RenderType.entityTranslucentCull(armorTexture(v)))
            : CUTOUT_BY_VARIANT.computeIfAbsent(armorVariant, v -> RenderType.entityCutout(armorTexture(v)));
        var vertexConsumer = context.multiBufferSource().getBuffer(renderType);

        // A cloaked yautja's buffer source drops armour passes, so skip the costly re-render into it.
        if (PredatorCloakRendering.isDiscarded(vertexConsumer)) {
            return;
        }

        var alphaValue = animatable.isInvisibleTo(localPlayer) ? 0 : 0.38;
        int color;

        if (isInvisible) {
            var alpha = (int) (alphaValue * 0xFF) << 24;
            color = (context.renderColor() & 0xFFFFFF) | alpha;
        } else {
            color = FALLBACK_COLOR;
        }

        var previousColor = context.renderColor();
        var previousConsumer = context.vertexConsumer();

        context.setRenderColor(color);
        context.setVertexConsumer(vertexConsumer);

        try {
            renderPipeline.reRender(context);
        } finally {
            // Leave the context as later layers expect it.
            context.setRenderColor(previousColor);
            context.setVertexConsumer(previousConsumer);
        }
    }

    @Override
    public void renderForBone(AzRendererPipelineContext<UUID, T> context, AzBone bone) {}
}
