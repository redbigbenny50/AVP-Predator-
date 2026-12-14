package com.predator.client.vision;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/**
 * The predator mask's night vision mode, client-only. Two parts:
 * <ul>
 * <li>Brightness: the same as vanilla night vision at full strength, read by the light map and the fog colour through
 * three small mixins. No potion effect is given, so there is no effect icon, no flicker as one would run out, and milk
 * can't clear it.</li>
 * <li>The look: the vision shader's night mode (vision.fsh) lays a light green tint over the real colours and shows
 * light sources bright white with no glow round them, so a light never blinds the wearer. It runs through the same post
 * effect as thermal and EM, so switching to or from it plays the wipe.</li>
 * </ul>
 */
public final class PredatorNightVision {

    private PredatorNightVision() {
        throw new UnsupportedOperationException();
    }

    /**
     * Whether {@code entity} is the local player looking through the mask in night vision. Off in third person, for a
     * spectator and on another entity's camera, like the rest of the vision.
     */
    public static boolean appliesTo(Entity entity) {
        return entity != null
            && entity == Minecraft.getInstance().player
            && PredatorVisionAccessor.isNightVisionActive();
    }
}
