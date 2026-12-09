package com.predator.client.cloak;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Vanilla's {@code entityNoOutline} without the translucency sort. With several cloaked yautja on screen that sort cost
 * 26-42% of the render thread, and each cloak pass is a faint colour-only layer where blend order is invisible.
 * <p>
 * Extends {@link RenderType} only to reach the protected state shards; never instantiated. {@code RenderType.create} is
 * opened by this mod's access transformer (NeoForge) and access widener (Fabric).
 */
public final class PredatorCloakRenderTypes extends RenderType {

    /** {@code true} restores vanilla's {@code entityNoOutline} (sorted) for every cloak pass. */
    private static final boolean SORT_CLOAK_PASSES = false;

    private static final Map<ResourceLocation, RenderType> UNSORTED_NO_OUTLINE = new HashMap<>();

    private PredatorCloakRenderTypes(
        String name,
        VertexFormat format,
        VertexFormat.Mode mode,
        int bufferSize,
        boolean affectsCrumbling,
        boolean sortOnUpload,
        Runnable setupState,
        Runnable clearState
    ) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
        throw new UnsupportedOperationException("holder for render type factories");
    }

    /**
     * {@code entityNoOutline(texture)} without the upload sort. Memoized per texture, so the result can be compared by
     * identity and reused across entities (which is what lets the batched replay share one batch per texture).
     */
    public static RenderType noOutline(ResourceLocation texture) {
        if (SORT_CLOAK_PASSES) {
            return RenderType.entityNoOutline(texture);
        }

        // Render thread only.
        return UNSORTED_NO_OUTLINE.computeIfAbsent(texture, PredatorCloakRenderTypes::createUnsortedNoOutline);
    }

    private static RenderType createUnsortedNoOutline(ResourceLocation texture) {
        var state = RenderType.CompositeState.builder()
            .setShaderState(RENDERTYPE_ENTITY_NO_OUTLINE_SHADER)
            .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setLightmapState(LIGHTMAP)
            .setOverlayState(OVERLAY)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(false);

        return RenderType.create(
            "predator_cloak_no_outline",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            false,
            state
        );
    }
}
