package com.predator.client.vision;

import com.predator.common.gameplay.component.PredatorVisionMode;

/**
 * Client-side state for the wipe that plays when the helmet's vision mode changes, started locally by the keybind.
 * {@link #progress()} drives the shader's {@code wipeLineX}; the old and new modes go to
 * {@code oldMode}/{@code newMode} as shader indices ({@link PredatorVisionMode#shaderIndex()}, not ordinals) so each
 * side of the sweep is coloured right.
 */
public final class PredatorVisionTransition {

    public static final long DEFAULT_DURATION_MS = 200L;

    private static volatile long durationMs = DEFAULT_DURATION_MS;

    private static long startTimeMs;

    private static PredatorVisionMode oldMode = PredatorVisionMode.REGULAR;

    private static PredatorVisionMode newMode = PredatorVisionMode.REGULAR;

    private PredatorVisionTransition() {
        throw new UnsupportedOperationException();
    }

    public static void begin(PredatorVisionMode from, PredatorVisionMode to) {
        startTimeMs = System.currentTimeMillis();
        oldMode = from;
        newMode = to;
    }

    /** @return progress in [0, 1]; 1 means transition complete (or never started). */
    public static float progress() {
        if (startTimeMs == 0) {
            return 1.0F;
        }

        var elapsed = System.currentTimeMillis() - startTimeMs;

        if (elapsed >= durationMs) {
            return 1.0F;
        }

        return elapsed / (float) durationMs;
    }

    public static boolean isActive() {
        return startTimeMs != 0 && progress() < 1.0F;
    }

    public static PredatorVisionMode oldMode() {
        return oldMode;
    }

    public static PredatorVisionMode newMode() {
        return newMode;
    }

    /**
     * @return the transition duration in milliseconds; {@link #DEFAULT_DURATION_MS} unless changed with
     *         {@code /avp_predator debug vision_transition_duration}
     */
    public static long durationMs() {
        return durationMs;
    }

    /**
     * Overrides the duration. Volatile: the debug command may run on the server thread while the render thread reads.
     */
    public static void setDurationMs(long newDurationMs) {
        durationMs = newDurationMs;
    }
}
