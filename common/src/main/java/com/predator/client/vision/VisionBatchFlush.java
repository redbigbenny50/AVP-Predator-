package com.predator.client.vision;

import com.predator.Predator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;

/**
 * Flushes the queued draws at a mob's boundary, whatever buffer source it was given. The vision's per-mob shader values
 * (lane, heat material) only apply while they are set, so a mob's vertices must be drawn before they are cleared. A
 * source that is not a {@code BufferSource} is flushed through the level's own buffer source (logged once by class
 * name).
 */
public final class VisionBatchFlush {

    private static boolean loggedOther;

    private VisionBatchFlush() {}

    public static void flush(MultiBufferSource buffer) {
        if (buffer instanceof MultiBufferSource.BufferSource bufferSource) {
            bufferSource.endBatch();
            return;
        }

        if (!loggedOther) {
            loggedOther = true;
            Predator.LOGGER.info(
                "[Predator][vision] entity buffer source {} is not a BufferSource; flushing the level buffer source instead",
                buffer == null ? "null" : buffer.getClass().getName()
            );
        }

        Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
    }
}
