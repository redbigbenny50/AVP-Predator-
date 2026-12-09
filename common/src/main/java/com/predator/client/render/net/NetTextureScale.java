package com.predator.client.render.net;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How much to scale the net's UVs so its mesh looks the same on every mob. The overlay re-renders the mob's model, so
 * the net is stretched across that mob's sheet; vanilla mobs are 16 texels per block, so sheet size is the only
 * variable and scaling UVs by {@code sheetSize / BASELINE} evens it out. Each texture is decoded once and cached; a
 * failure falls back to 1.
 */
public final class NetTextureScale {

    /** The sheet size everything is normalised to; most mobs use 64, so the common path multiplies by 1. */
    private static final float BASELINE = 64.0F;

    private static final Map<ResourceLocation, Float> CACHE = new ConcurrentHashMap<>();

    private NetTextureScale() {
        throw new UnsupportedOperationException();
    }

    /**
     * {@return the UV multiplier that makes this mob's net match everything else's} Takes a function because
     * {@code getTextureLocation} is protected on the render layer.
     */
    public static <T> float forEntity(T entity, java.util.function.Function<T, ResourceLocation> texture) {
        var location = texture.apply(entity);

        return location == null ? 1.0F : CACHE.computeIfAbsent(location, NetTextureScale::measure);
    }

    private static float measure(ResourceLocation texture) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(texture);

        if (resource.isEmpty()) {
            return 1.0F;
        }

        try (var stream = resource.get().open(); var image = NativeImage.read(stream)) {
            return image.getWidth() / BASELINE;
        } catch (Exception exception) {
            // A texture that won't decode is a cosmetic problem for one mob; don't take down the render thread.
            return 1.0F;
        }
    }

    /** Called on world change; a resource pack can swap a mob's texture for one of a different size. */
    public static void clear() {
        CACHE.clear();
    }
}
