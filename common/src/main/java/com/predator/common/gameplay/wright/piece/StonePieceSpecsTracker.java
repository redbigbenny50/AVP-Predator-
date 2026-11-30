package com.predator.common.gameplay.wright.piece;

/**
 * ⚠ GENERATED - the part lists, outline and collision boxes of the Tracker pieces, straight out of their exported
 * models. Kept in their own class, one method per piece, so no single static initialiser outgrows the JVM's 64 KB
 * method limit. Edit the models and re-export rather than hand-editing the numbers.
 */
final class StonePieceSpecsTracker {

    private StonePieceSpecsTracker() {}

    static WrightPieceSpec trackerTable() {
        // Nov 9 - his remade tracker table: base, column and top (raised to 16), then the map, roll, pen and scraps.
        return new WrightPieceSpec(
            "tracker_table",
            new int[][] { { 0, 0, 0 } },
            new double[][][] {
                {
                    { 0.0, 0.0, 0.0, 16.0, 2.0, 16.0 },
                    { 2.0, 2.0, 2.0, 14.0, 14.0, 14.0 },
                    { 0.0, 14.0, 0.0, 16.0, 16.0, 16.0 },
                    { 2.0, 15.54, 1.31, 11.0, 19.14, 8.16 },
                    { 11.85, 16.0, 1.68, 12.85, 17.0, 5.67 },
                    { 2.45, 15.26, 5.93, 10.45, 18.41, 8.0 },
                    { 10.49, 16.0, 9.29, 14.41, 18.0, 13.21 },
                    { 1.29, 15.0, 9.77, 6.14, 17.0, 14.07 },
                    { 6.58, 15.95, 10.29, 9.96, 16.95, 14.75 },
                    { 11.3, 15.9, 11.35, 14.7, 17.5, 14.74 } } },
            new double[][][] {
                { { 0.0, 0.0, 0.0, 16.0, 2.0, 16.0 }, { 2.0, 2.0, 2.0, 14.0, 14.0, 14.0 }, { 0.0, 14.0, 0.0, 16.0, 16.0, 16.0 } } },
            new double[][] {},
            0,
            false,
            false,
            false,
            0,
            null,
            false,
            false,
            new double[0][]
        );
    }

    static WrightPieceSpec mapHide() {
        return new WrightPieceSpec(
            "map_hide",
            new int[][] { { 0, 0, 0 } },
            new double[][][] {
                {
                    { 0.0, 1.0, 15.0, 16.0, 2.0, 16.0 },
                    { 0.0, 14.0, 15.0, 16.0, 15.0, 16.0 },
                    { 0.0, 2.0, 15.0, 1.0, 14.0, 16.0 },
                    { 15.0, 2.0, 15.0, 16.0, 14.0, 16.0 },
                    { 1.0, 2.0, 15.0, 15.0, 14.0, 16.0 } } },
            new double[][][] {
                {
                    { 0.0, 1.0, 15.0, 16.0, 2.0, 16.0 },
                    { 0.0, 14.0, 15.0, 16.0, 15.0, 16.0 },
                    { 0.0, 2.0, 15.0, 1.0, 14.0, 16.0 },
                    { 15.0, 2.0, 15.0, 16.0, 14.0, 16.0 } } },
            new double[][] {},
            0,
            false,
            true,
            false,
            0,
            null,
            false,
            false,
            new double[0][]
        );
    }

    static WrightPieceSpec trailMarker() {
        return new WrightPieceSpec(
            "trail_marker",
            new int[][] { { 0, 0, 0 } },
            new double[][][] {
                { { 2.0, 0.0, 2.0, 14.0, 4.0, 14.0 }, { 4.0, 4.0, 4.0, 12.0, 8.0, 12.0 }, { 6.0, 8.0, 5.0, 11.0, 11.0, 11.0 } } },
            new double[][][] {
                { { 2.0, 0.0, 2.0, 14.0, 4.0, 14.0 }, { 4.0, 4.0, 4.0, 12.0, 8.0, 12.0 }, { 6.0, 8.0, 5.0, 11.0, 11.0, 11.0 } } },
            new double[][] {},
            0,
            false,
            false,
            false,
            0,
            null,
            false,
            false,
            new double[0][]
        );
    }

    static WrightPieceSpec waystone() {
        return new WrightPieceSpec(
            "waystone",
            new int[][] { { 0, 0, 0 }, { 0, 1, 0 } },
            new double[][][] {
                { { 2.0, 0.0, 2.0, 14.0, 2.0, 14.0 }, { 4.0, 2.0, 5.0, 12.0, 16.0, 11.0 } },
                { { 4.0, 0.0, 5.0, 12.0, 14.0, 11.0 }, { 3.0, 14.0, 4.0, 13.0, 16.0, 12.0 } } },
            new double[][][] {
                { { 2.0, 0.0, 2.0, 14.0, 2.0, 14.0 }, { 4.0, 2.0, 5.0, 12.0, 16.0, 11.0 } },
                { { 4.0, 0.0, 5.0, 12.0, 14.0, 11.0 }, { 3.0, 14.0, 4.0, 13.0, 16.0, 12.0 } } },
            new double[][] {},
            0,
            false,
            false,
            false,
            0,
            null,
            false,
            false,
            new double[0][]
        );
    }

    static WrightPieceSpec ropeBoard() {
        return new WrightPieceSpec(
            "rope_board",
            new int[][] { { 0, 0, 0 } },
            new double[][][] {
                {
                    { 0.0, 2.0, 15.0, 16.0, 14.0, 16.0 },
                    { 3.0, 3.0, 14.0, 4.0, 13.0, 15.0 },
                    { 2.5, 9.0, 14.0, 4.5, 10.0, 15.0 },
                    { 7.0, 3.0, 14.0, 8.0, 13.0, 15.0 },
                    { 6.5, 9.0, 14.0, 8.5, 10.0, 15.0 },
                    { 11.0, 3.0, 14.0, 12.0, 13.0, 15.0 },
                    { 10.5, 9.0, 14.0, 12.5, 10.0, 15.0 } } },
            new double[][][] { { { 0.0, 2.0, 15.0, 16.0, 14.0, 16.0 } } },
            new double[][] {},
            0,
            false,
            true,
            false,
            0,
            null,
            false,
            false,
            new double[0][]
        );
    }

    static WrightPieceSpec spyglassStand() {
        return new WrightPieceSpec(
            "spyglass_stand",
            new int[][] { { 0, 0, 0 } },
            new double[][][] {
                {
                    { 4.0, 13.0, 4.6, 12.0, 15.0, 13.6 },
                    { 2.0, 0.0, 10.98, 5.94, 14.98, 15.32 },
                    { 10.06, 0.0, 10.98, 14.0, 14.98, 15.32 },
                    { 2.0, 0.0, 1.88, 5.94, 15.0, 5.96 },
                    { 10.06, 0.0, 1.88, 14.0, 15.0, 5.96 },
                    { 4.02, 14.63, 6.63, 6.82, 15.77, 9.37 },
                    { 4.8, 14.5, 5.1, 6.8, 15.5, 7.1 },
                    { 6.0, 15.0, 0.0, 10.0, 16.0, 12.85 } } },
            new double[][][] {
                {
                    { 4.0, 13.0, 4.6, 12.0, 15.0, 13.6 },
                    { 2.0, 0.0, 10.98, 5.94, 14.98, 15.32 },
                    { 10.06, 0.0, 10.98, 14.0, 14.98, 15.32 },
                    { 2.0, 0.0, 1.88, 5.94, 15.0, 5.96 },
                    { 10.06, 0.0, 1.88, 14.0, 15.0, 5.96 },
                    { 4.02, 14.63, 6.63, 6.82, 15.77, 9.37 },
                    { 4.8, 14.5, 5.1, 6.8, 15.5, 7.1 } } },
            new double[][] {},
            0,
            false,
            false,
            false,
            0,
            null,
            false,
            false,
            new double[0][]
        );
    }

    static WrightPieceSpec footprintCasts() {
        return new WrightPieceSpec(
            "footprint_casts",
            new int[][] { { 0, 0, 0 } },
            new double[][][] {
                { { 2.0, 0.0, 3.0, 7.0, 1.0, 8.0 }, { 7.0, 0.0, 4.0, 13.0, 1.0, 9.0 }, { 6.0, 0.0, 9.0, 11.0, 1.0, 13.0 } } },
            new double[][][] {
                { { 2.0, 0.0, 3.0, 7.0, 1.0, 8.0 }, { 7.0, 0.0, 4.0, 13.0, 1.0, 9.0 }, { 6.0, 0.0, 9.0, 11.0, 1.0, 13.0 } } },
            new double[][] {},
            0,
            false,
            false,
            false,
            0,
            null,
            false,
            false,
            new double[0][]
        );
    }

    static WrightPieceSpec scoutPack() {
        return new WrightPieceSpec(
            "scout_pack",
            new int[][] { { 0, 0, 0 }, { 0, 1, 0 } },
            new double[][][] {
                {
                    { 3.48, 0.0, 5.95, 12.57, 9.0, 11.1 },
                    { 3.96, 0.0, 4.76, 11.99, 5.0, 6.89 },
                    { 3.07, 8.7, 5.44, 13.18, 11.7, 11.62 },
                    { 4.47, 5.7, 9.97, 7.5, 12.7, 12.02 },
                    { 5.08, 11.3, 10.48, 7.09, 13.3, 11.51 },
                    { 4.68, 13.0, 10.74, 7.68, 16.0, 11.24 },
                    { 13.02, 5.89, 6.11, 13.63, 8.85, 11.12 },
                    { 1.4, 5.4, 7.11, 3.45, 7.4, 10.15 },
                    { 2.29, 10.97, 10.13, 7.42, 16.0, 13.09 },
                    { 7.55, 5.88, 5.01, 12.56, 8.96, 6.04 },
                    { 7.32, 6.08, 11.31, 12.91, 10.22, 12.55 },
                    { 2.78, 6.88, 4.55, 8.08, 10.09, 6.52 },
                    { 0.0, 0.0, 7.49, 3.73, 16.0, 9.53 } },
                {
                    { 4.68, 0.0, 10.74, 7.68, 5.0, 11.24 },
                    { 2.29, 0.0, 10.13, 7.42, 3.38, 13.09 },
                    { 0.0, 0.0, 7.49, 3.73, 15.72, 9.53 } } },
            new double[][][] {
                {
                    { 3.48, 0.0, 5.95, 12.57, 9.0, 11.1 },
                    { 3.96, 0.0, 4.76, 11.99, 5.0, 6.89 },
                    { 3.07, 8.7, 5.44, 13.18, 11.7, 11.62 },
                    { 4.47, 5.7, 9.97, 7.5, 12.7, 12.02 },
                    { 5.08, 11.3, 10.48, 7.09, 13.3, 11.51 },
                    { 13.02, 5.89, 6.11, 13.63, 8.85, 11.12 },
                    { 1.4, 5.4, 7.11, 3.45, 7.4, 10.15 },
                    { 2.29, 10.97, 10.13, 7.42, 16.0, 13.09 },
                    { 7.55, 5.88, 5.01, 12.56, 8.96, 6.04 },
                    { 7.32, 6.08, 11.31, 12.91, 10.22, 12.55 },
                    { 2.78, 6.88, 4.55, 8.08, 10.09, 6.52 } },
                { { 2.29, 0.0, 10.13, 7.42, 3.38, 13.09 } } },
            new double[][] {},
            0,
            false,
            false,
            false,
            0,
            null,
            false,
            false,
            new double[0][]
        );
    }

    static WrightPieceSpec signalHorn() {
        return new WrightPieceSpec(
            "signal_horn",
            new int[][] { { 0, 0, 0 }, { 0, 1, 0 } },
            // Nov 26 - his v2 signal horn: the whole model is drawn by the lower block; these boxes follow its pole and
            // horn.
            new double[][][] {
                { { 3.0, 0.0, 3.0, 13.0, 2.0, 13.0 }, { 6.0, 1.6, 6.0, 10.0, 4.6, 10.0 }, { 6.59, 4.0, 6.59, 9.41, 16.0, 9.41 } },
                {
                    { 6.59, 0.0, 6.59, 9.41, 13.0, 9.41 },
                    { 7.0, 7.03, 7.99, 9.0, 10.41, 12.45 },
                    { 6.5, 6.25, 4.88, 9.5, 10.55, 9.72 },
                    { 6.1, 6.88, 1.19, 10.1, 13.24, 7.55 } } },
            new double[][][] {
                { { 3.0, 0.0, 3.0, 13.0, 2.0, 13.0 }, { 6.0, 1.6, 6.0, 10.0, 4.6, 10.0 }, { 6.59, 4.0, 6.59, 9.41, 16.0, 9.41 } },
                {
                    { 6.59, 0.0, 6.59, 9.41, 13.0, 9.41 },
                    { 7.0, 7.03, 7.99, 9.0, 10.41, 12.45 },
                    { 6.5, 6.25, 4.88, 9.5, 10.55, 9.72 },
                    { 6.1, 6.88, 1.19, 10.1, 13.24, 7.55 } } },
            new double[][] {},
            0,
            false,
            false,
            false,
            0,
            null,
            false,
            false,
            new double[0][]
        );
    }
}
