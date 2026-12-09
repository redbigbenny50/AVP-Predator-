package com.predator.common.gameplay.wright.piece;

/**
 * One stone / ornate Wright piece, as exported from its model. Every box is in pixels, in the piece's own cell space
 * (0..16 per block), authored facing north with the front on -z.
 *
 * @param parts      the cells the piece fills, as {x, y, z}: +x is to the right as you face the front, +y up, +z back.
 *                   Cells with nothing in them are left out, so an archway's opening is real air.
 * @param outline    per part, the boxes that make up its outline (everything drawn in that cell)
 * @param collision  per part, the boxes you bump into. Walk-through pieces leave their opening out of this.
 * @param seats      seat points {x, y, z} in piece pixels (the cushion top), empty when the piece cannot be sat on
 * @param storage    container slots (0, 9 or 27)
 * @param bed        true when a worshipper counts this as a bed
 * @param mirror     true when right-clicking it with an empty hand flips it left/right
 * @param light      light level of the lit parts
 * @param lightParts the parts that give light (all parts when null)
 * @param fills      true when glass bottles and buckets used on it fill with water (Water Jar, Well, Fountain, Trough)
 * @param hanging    true when it hangs from the block above (the Clay Lantern) and falls when that is gone
 * @param slots      display spots (the shelves): per spot {anchor x, y, z (where an item stands), item scale, then the
 *                   centre x, y, z of its default group, used to tell which spot a click was on}. Empty for others.
 */
public record WrightPieceSpec(
    String id,
    int[][] parts,
    double[][][] outline,
    double[][][] collision,
    double[][] seats,
    int storage,
    boolean bed,
    boolean wall,
    boolean mirror,
    int light,
    int[][] lightParts,
    boolean fills,
    boolean hanging,
    double[][] slots
) {

    /** Index of the part at {x, y, z}, or -1 when the piece leaves that cell empty. */
    public int partIndex(int x, int y, int z) {
        for (int i = 0; i < parts.length; i++) {
            var part = parts[i];

            if (part[0] == x && part[1] == y && part[2] == z) {
                return i;
            }
        }

        return -1;
    }

    public boolean lights(int x, int y, int z) {
        if (light <= 0) {
            return false;
        }

        if (lightParts == null) {
            return true;
        }

        for (var part : lightParts) {
            if (part[0] == x && part[1] == y && part[2] == z) {
                return true;
            }
        }

        return false;
    }
}
