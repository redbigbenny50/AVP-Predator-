package com.predator.common.gameplay.wright.piece;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

import java.util.Map;

/**
 * Nov 21 - [stated] "unless it does already anything with a flame or something with a smoke based name like incense or
 * smoke needs to have a smoke particle effect", "adjusted for size of course".
 * <p>
 * Every flame drawn on a Wright piece smokes, from the top of the flame, by how big it is:
 * <ul>
 * <li>a candle wick (1px): an occasional single wisp, like a vanilla candle;</li>
 * <li>a small flame (up to 3px - candles, lanterns, skull lamp): a thin wisp, a little more often;</li>
 * <li>a torch-sized flame (up to 6px - torches, sconces, lamp post, mantel): steady smoke with the odd thick puff;</li>
 * <li>a fire (wider - braziers, fire bowl, hearth, forge, the arena brazier): a tall campfire column spread across the
 * fire, plus thick smoke.</li>
 * </ul>
 * The smoking pit has no flame drawn - it smoulders: each cut of meat on the grate gives off small-flame smoke. The
 * incense burner and the smoke bowl already had their own smoke (PieceUses.smoke) and are not listed here.
 * <p>
 * ⚠ GENERATED - the emitters come straight from the exported models: each fire sheet pair (the vanilla fire texture)
 * and each orange-tipped candle wick. {x, y, z, width} in piece pixels, facing north, x/z relative to the origin block
 * (other parts sit at 16px steps), y the top of the flame. Re-export rather than hand-editing.
 * <p>
 * Client only in effect: it is called from animateTick, which only runs on the client, and only for the piece's origin
 * block, so a multi-block piece smokes once.
 */
public final class PieceSmoke {

    private static final Map<String, double[][]> EMITTERS = Map.ofEntries(
        Map.entry("bone_altar", new double[][] { { 2.5, 22.0, 2.5, 2.0 }, { 13.5, 22.0, 2.5, 2.0 }, { 2.5, 22.0, 13.5, 2.0 } }),
        Map.entry(
            "boundary_marker",
            new double[][] { { 4.03, 7.76, 4.27, 1.0 }, { 12.25, 6.77, 5.73, 1.0 }, { 9.04, 10.74, 6.51, 1.0 }, { 9.0, 7.27, 12.08, 1.0 } }
        ),
        Map.entry(
            "candle_cluster",
            new double[][] {
                { 3.0, 12.0, 3.0, 2.0 },
                { 7.0, 16.0, 4.0, 2.0 },
                { 11.0, 10.0, 3.0, 2.0 },
                { 4.0, 9.0, 8.0, 2.0 },
                { 9.0, 13.0, 8.0, 2.0 },
                { 13.0, 11.0, 7.0, 2.0 },
                { 6.0, 14.0, 12.0, 2.0 },
                { 11.0, 8.0, 12.0, 2.0 },
                { 14.0, 10.0, 11.0, 2.0 } }
        ),
        Map.entry("clay_candles", new double[][] { { 5.0, 9.0, 6.0, 2.0 }, { 9.0, 8.0, 8.0, 2.0 } }),
        Map.entry("clay_hearth", new double[][] { { 8.0, 23.0, 8.0, 8.0 } }),
        Map.entry("clay_lantern", new double[][] { { 8.0, 8.0, 8.0, 3.0 } }),
        Map.entry("fire_bowl", new double[][] { { 8.0, 18.0, 8.0, 10.0 } }),
        Map.entry("hearth_mantel", new double[][] { { 8.0, 9.0, 10.5, 6.0 } }),
        Map.entry("lamp_post", new double[][] { { 8.0, 34.0, 8.0, 6.0 } }),
        Map.entry("skull_lamp", new double[][] { { 8.0, 18.0, 8.0, 3.0 } }),
        Map.entry(
            "smoking_pit",
            new double[][] {
                { 24.52, 11.0, 9.97, 3.0 },
                { 19.12, 11.0, 5.77, 3.0 },
                { 8.94, 11.0, 5.96, 3.0 },
                { 15.07, 11.0, 9.77, 3.0 },
                { 5.29, 11.0, 10.97, 3.0 } }
        ),
        Map.entry(
            "spirit_totem",
            new double[][] {
                { 4.45, 7.8, 5.15, 1.0 },
                { 11.84, 6.68, 4.9, 1.0 },
                { 9.67, 5.08, 4.25, 1.0 },
                { 4.95, 7.7, 10.57, 1.0 },
                { 6.65, 6.7, 11.38, 1.0 },
                { 11.25, 6.31, 11.2, 1.0 } }
        ),
        Map.entry("standing_brazier", new double[][] { { 8.0, 22.0, 8.0, 8.0 } }),
        Map.entry("stone_forge", new double[][] { { 8.0, 28.0, 7.0, 10.0 } }),
        Map.entry("temple_brazier", new double[][] { { 8.0, 32.0, 8.0, 12.0 } }),
        Map.entry("torch_post", new double[][] { { 8.0, 36.0, 8.0, 5.0 } }),
        Map.entry("wall_sconce", new double[][] { { 8.0, 16.0, 13.0, 4.0 } })
    );

    private PieceSmoke() {}

    /**
     * Smoke from every flame of piece {@code id}, if it has any.
     *
     * @param origin   the piece's origin block
     * @param facing   the piece's facing
     * @param mirrored whether the piece is flipped left/right (the same flip its seats take)
     */
    public static void flames(String id, Level level, BlockPos origin, Direction facing, boolean mirrored, RandomSource random) {
        var emitters = EMITTERS.get(id);

        if (emitters == null) {
            return;
        }

        for (var emitter : emitters) {
            // Centred on the origin block, x flipped first when mirrored, then turned like the model (as seats are).
            var x = emitter[0] / 16.0D - 0.5D;
            var z = emitter[2] / 16.0D - 0.5D;

            if (mirrored) {
                x = -x;
            }

            double wx;
            double wz;

            switch (facing) {
                case EAST -> {
                    wx = -z;
                    wz = x;
                }
                case SOUTH -> {
                    wx = -x;
                    wz = -z;
                }
                case WEST -> {
                    wx = z;
                    wz = -x;
                }
                default -> {
                    wx = x;
                    wz = z;
                }
            }

            emit(level, origin.getX() + 0.5D + wx, origin.getY() + emitter[1] / 16.0D, origin.getZ() + 0.5D + wz, emitter[3], random);
        }
    }

    /**
     * One flame's smoke, sized to the flame.
     *
     * @param x     the top centre of the flame, world
     * @param width the flame's width in pixels
     */
    public static void emit(Level level, double x, double y, double z, double width, RandomSource random) {
        // Spread over most of the flame's width, so a wide fire does not smoke from one point.
        var spread = width / 16.0D * 0.7D;

        if (width <= 1.5D) {
            if (random.nextFloat() < 0.3F) {
                level.addParticle(ParticleTypes.SMOKE, x, y + 0.05D, z, 0.0D, 0.0D, 0.0D);
            }
        } else if (width <= 3.0D) {
            if (random.nextFloat() < 0.45F) {
                level.addParticle(ParticleTypes.SMOKE, jitter(x, spread, random), y + 0.05D, jitter(z, spread, random), 0.0D, 0.01D, 0.0D);
            }
        } else if (width <= 6.0D) {
            if (random.nextFloat() < 0.7F) {
                level.addParticle(ParticleTypes.SMOKE, jitter(x, spread, random), y + 0.05D, jitter(z, spread, random), 0.0D, 0.02D, 0.0D);
            }

            if (random.nextFloat() < 0.12F) {
                level.addParticle(
                    ParticleTypes.LARGE_SMOKE,
                    jitter(x, spread, random),
                    y + 0.1D,
                    jitter(z, spread, random),
                    0.0D,
                    0.02D,
                    0.0D
                );
            }
        } else {
            // A campfire's column: the same chance and count as vanilla's campfire, spread across the fire.
            if (random.nextFloat() < 0.11F) {
                var count = random.nextInt(2) + 2;

                for (var i = 0; i < count; i++) {
                    level.addAlwaysVisibleParticle(
                        ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        true,
                        jitter(x, spread, random),
                        y + random.nextDouble() * 0.3D,
                        jitter(z, spread, random),
                        0.0D,
                        0.07D,
                        0.0D
                    );
                }
            }

            if (random.nextFloat() < 0.5F) {
                level.addParticle(
                    ParticleTypes.LARGE_SMOKE,
                    jitter(x, spread, random),
                    y + 0.1D,
                    jitter(z, spread, random),
                    0.0D,
                    0.03D,
                    0.0D
                );
            }
        }
    }

    private static double jitter(double centre, double spread, RandomSource random) {
        return centre + (random.nextDouble() - 0.5D) * spread;
    }
}
