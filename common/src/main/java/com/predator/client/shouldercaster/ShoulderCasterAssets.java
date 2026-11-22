package com.predator.client.shouldercaster;

import com.google.gson.JsonParser;
import com.predator.Predator;
import com.predator.PredatorResources;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Nov 18 - the shoulder caster's model, clips and texture, read once from the resource packs on first use.
 * <p>
 * ⚠ Read once per game. After changing the geo or animation file, restart the client to see it.
 */
public final class ShoulderCasterAssets {

    /** The model. */
    public static final ResourceLocation GEO = PredatorResources.location("geo/item/shoulder_caster.geo.json");

    /** The clips. */
    public static final ResourceLocation ANIMATION = PredatorResources.location("animations/item/shoulder_caster.animation.json");

    /** The texture. */
    public static final ResourceLocation TEXTURE = PredatorResources.location("textures/item/shoulder_caster.png");

    /** The tip of the barrel, in the {@code gBarrel} group's own pixels - where the bolt and the lasers leave. */
    public static final double[] BARREL_TIP = { -3.53028D, 29.25D, 5.27558D };

    /** The back of the barrel, same group - with the tip, the direction the caster points. */
    public static final double[] BARREL_BASE = { -3.53028D, 25.75D, 5.27558D };

    private static @Nullable ShoulderCasterGeo geo;

    private static @Nullable ShoulderCasterClips clips;

    private static boolean tried;

    private ShoulderCasterAssets() {
        throw new UnsupportedOperationException();
    }

    /** {@return the model, or null if it could not be read} */
    public static @Nullable ShoulderCasterGeo geo() {
        load();
        return geo;
    }

    /** {@return the clips, or null if they could not be read} */
    public static @Nullable ShoulderCasterClips clips() {
        load();
        return clips;
    }

    private static void load() {
        if (tried) {
            return;
        }

        tried = true;

        try {
            var manager = Minecraft.getInstance().getResourceManager();

            try (var reader = new InputStreamReader(manager.open(GEO), StandardCharsets.UTF_8)) {
                geo = ShoulderCasterGeo.parse(JsonParser.parseReader(reader).getAsJsonObject());
            }

            try (var reader = new InputStreamReader(manager.open(ANIMATION), StandardCharsets.UTF_8)) {
                clips = ShoulderCasterClips.parse(JsonParser.parseReader(reader).getAsJsonObject());
            }
        } catch (Exception exception) {
            geo = null;
            clips = null;
            Predator.LOGGER.error("[Predator] could not read the shoulder caster model", exception);
        }
    }
}
