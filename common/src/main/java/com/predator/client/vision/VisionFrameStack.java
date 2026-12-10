package com.predator.client.vision;

/**
 * The vision mixins' per-render bookkeeping: one int of flags per render call in progress (nested calls stack up), so
 * the RETURN hook undoes exactly what the HEAD hook did. Kept per thread in each mixin. Replaces a new int[] per entity
 * per frame: pushing and popping here allocate nothing once the array has grown to the deepest nesting seen.
 */
public final class VisionFrameStack {

    private int[] frames = new int[16];

    private int size;

    /** Starts a frame with no flags. */
    public void push() {
        if (size == frames.length) {
            frames = java.util.Arrays.copyOf(frames, size * 2);
        }

        frames[size++] = 0;
    }

    /** Sets a flag on the newest frame. */
    public void set(int flag) {
        if (size > 0) {
            frames[size - 1] |= flag;
        }
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /** {@return the newest frame's flags} removing it. Only call when not empty. */
    public int pop() {
        return frames[--size];
    }
}
