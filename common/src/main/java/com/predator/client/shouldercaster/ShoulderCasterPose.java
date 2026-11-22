package com.predator.client.shouldercaster;

import java.util.HashMap;
import java.util.Map;

/**
 * One frame's pose for the shoulder caster: what the clips set on each group, and any extra turn (the aim) to apply at
 * a group's pivot ahead of its own rotation.
 */
public final class ShoulderCasterPose {

    /** Group name to {rotX, rotY, rotZ, posX, posY, posZ}, bedrock clip values. */
    private final Map<String, float[]> offsets = new HashMap<>();

    private final Map<String, Mat> extras = new HashMap<>();

    /**
     * Sets a group's clip offsets.
     *
     * @param bone   the group
     * @param values rotation x y z then position x y z, bedrock values
     */
    public void setOffset(String bone, float[] values) {
        offsets.put(bone, values);
    }

    /**
     * {@return a group's clip offsets, or null}
     *
     * @param bone the group
     */
    public float[] offset(String bone) {
        return offsets.get(bone);
    }

    /**
     * Sets an extra turn at a group's pivot, applied in its parent's frame before the group's own rotation.
     *
     * @param bone   the group
     * @param matrix the turn
     */
    public void setExtra(String bone, Mat matrix) {
        extras.put(bone, matrix);
    }

    /**
     * {@return a group's extra turn, or null}
     *
     * @param bone the group
     */
    public Mat extra(String bone) {
        return extras.get(bone);
    }
}
