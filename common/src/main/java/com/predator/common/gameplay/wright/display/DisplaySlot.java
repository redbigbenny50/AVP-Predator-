package com.predator.common.gameplay.wright.display;

/**
 * Where one displayed item sits, in model pixels: x and z measured from the CENTRE of the piece's origin block (the
 * same space its model was authored in, facing north), y up from its floor. The rotations (degrees) and scale are
 * applied on top of the item's own FIXED display transform - the item-frame view.
 * <p>
 * ⚠ These are first-pass values set from the concept renders. Every placement lives in {@link DisplayBlocks}, one line
 * per slot, so a nudge after seeing them in game is a one-number change.
 */
public record DisplaySlot(
    float x,
    float y,
    float z,
    float yRot,
    float xRot,
    float zRot,
    float scale
) {

    public static DisplaySlot at(float x, float y, float z, float scale) {
        return new DisplaySlot(x, y, z, 0.0F, 0.0F, 0.0F, scale);
    }

    public DisplaySlot rotated(float yRot, float xRot, float zRot) {
        return new DisplaySlot(x, y, z, yRot, xRot, zRot, scale);
    }
}
