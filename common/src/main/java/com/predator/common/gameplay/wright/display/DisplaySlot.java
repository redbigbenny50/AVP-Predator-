package com.predator.common.gameplay.wright.display;

/**
 * Where one displayed item sits, in model pixels: x and z from the centre of the piece's origin block (facing north, as
 * the model was authored), y up from its floor. Rotations (degrees) and scale apply on top of the item's FIXED display
 * transform. Every placement lives in {@link DisplayBlocks}, one line per slot.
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
