package com.predator.client.shouldercaster;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Nov 18 - the world camera, captured at the top of each world render, so the shoulder caster's reticle can put the
 * triangle where the target is on screen.
 * <p>
 * ⚠ Captured, not rebuilt: the field of view moves with sprinting, speed effects and other mods, and by the time the
 * HUD draws the projection has been swapped for the GUI's flat one. Positions are camera-relative.
 */
public final class CasterCameraMatrices {

    private static final Matrix4f FRUSTUM = new Matrix4f();

    private static final Matrix4f PROJECTION = new Matrix4f();

    private static Vec3 cameraPosition = Vec3.ZERO;

    private static boolean valid;

    private CasterCameraMatrices() {
        throw new UnsupportedOperationException();
    }

    /** {@return whether a world camera has been captured} */
    public static boolean isValid() {
        return valid;
    }

    /** {@return the camera's position this frame} */
    public static Vec3 cameraPosition() {
        return cameraPosition;
    }

    /** {@return a copy of this frame's camera rotation} */
    public static Matrix4f frustum() {
        return new Matrix4f(FRUSTUM);
    }

    /** {@return a copy of this frame's projection} */
    public static Matrix4f projection() {
        return new Matrix4f(PROJECTION);
    }

    /**
     * Stores this frame's camera.
     *
     * @param position   the camera's position
     * @param frustum    its rotation
     * @param projection its projection
     */
    public static void capture(Vec3 position, Matrix4f frustum, Matrix4f projection) {
        cameraPosition = position;
        FRUSTUM.set(frustum);
        PROJECTION.set(projection);
        valid = true;
    }

    /**
     * {@return a world position on screen, GUI-scaled, or null when it is behind the camera}
     *
     * @param world  the position
     * @param width  the GUI width
     * @param height the GUI height
     */
    public static float @Nullable [] project(Vec3 world, int width, int height) {
        if (!valid) {
            return null;
        }

        var vector = new Vector4f(
            (float) (world.x - cameraPosition.x),
            (float) (world.y - cameraPosition.y),
            (float) (world.z - cameraPosition.z),
            1.0F
        );

        vector.mul(FRUSTUM);
        vector.mul(PROJECTION);

        // ⚠ Behind the camera w is negative, and dividing by it would put the triangle MIRRORED in front of the player.
        if (vector.w <= 0.0F) {
            return null;
        }

        return new float[] { (vector.x / vector.w * 0.5F + 0.5F) * width, (1.0F - (vector.y / vector.w * 0.5F + 0.5F)) * height };
    }
}
