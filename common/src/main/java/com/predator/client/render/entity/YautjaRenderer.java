package com.predator.client.render.entity;

import com.blib.api.client.render.v1.entity.AzEntityRenderer;
import com.blib.api.client.render.v1.entity.AzEntityRendererConfig;
import com.predator.PredatorResources;
import com.predator.client.animation.entity.YautjaAnimator;
import com.predator.client.render.layer.YautjaArmorLayer;
import com.predator.client.render.layer.YautjaItemLayer;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaBody;
import com.predator.common.gameplay.entity.living.yautja.YautjaVariant;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;

public class YautjaRenderer extends AzEntityRenderer<Yautja> {

    /**
     * One geo per body (Jungle, Brute, Elder, Brute Leader, Ancient, Wolf), all driven by the one animation file. BLib
     * gives each yautja its own animator for its own model, so different bodies never share bones.
     */
    private static final Map<YautjaBody, ResourceLocation> MODEL_BY_BODY = new EnumMap<>(YautjaBody.class);

    static {
        for (var body : YautjaBody.values()) {
            MODEL_BY_BODY.put(body, PredatorResources.entityGeoModelLocation(body.geo()));
        }
    }

    /**
     * One render type per variant, built on first use. Never in a static initialiser: on Fabric this class can load
     * before the render system is up, which crashed the client at world load with no crash report.
     */
    private static final Map<YautjaVariant, RenderType> CUTOUT_BY_VARIANT = new EnumMap<>(YautjaVariant.class);

    private static final Map<YautjaVariant, RenderType> TRANSLUCENT_BY_VARIANT = new EnumMap<>(YautjaVariant.class);

    public YautjaRenderer(EntityRendererProvider.Context context) {
        super(
            AzEntityRendererConfig.<Yautja>builder(
                yautja -> MODEL_BY_BODY.get(yautja.getBody()),
                yautja -> variantTexture(yautja.getVariant())
            )
                .setRenderType(YautjaRenderer::getRenderType)
                .setAnimatorProvider(YautjaAnimator::new)
                .addRenderLayer(new YautjaArmorLayer<>())
                .addRenderLayer(new YautjaItemLayer())
                .setShadowRadius(0.5F)
                .build(),
            context
        );
    }

    private static RenderType getRenderType(Yautja yautja) {
        var variant = yautja.getVariant();

        return yautja.isInvisible()
            ? translucentFor(variant)
            : cutoutFor(variant);
    }

    /**
     * The single source of truth for a variant's texture; public because the cloak must identify the body pass by the
     * same location, or tiger and brush variants vanish when cloaked.
     */
    public static ResourceLocation variantTexture(YautjaVariant variant) {
        return PredatorResources.entityTextureLocation(variant.texture());
    }

    /** Resolved on first draw, then cached. RenderType itself memoizes, so this map is just to avoid re-deriving. */
    private static RenderType cutoutFor(YautjaVariant variant) {
        return CUTOUT_BY_VARIANT.computeIfAbsent(
            variant,
            v -> RenderType.entityCutoutNoCull(variantTexture(v))
        );
    }

    private static RenderType translucentFor(YautjaVariant variant) {
        return TRANSLUCENT_BY_VARIANT.computeIfAbsent(
            variant,
            v -> RenderType.entityTranslucent(variantTexture(v))
        );
    }
}
