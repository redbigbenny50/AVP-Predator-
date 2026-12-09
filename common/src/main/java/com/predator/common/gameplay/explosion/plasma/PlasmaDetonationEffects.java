package com.predator.common.gameplay.explosion.plasma;

import com.blib.api.common.explosion.v1.Explosion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * What the gauntlet's plasma detonation does to one sampled block: air inside the sphere, fire seeded on the crater
 * floor, and a scorched rim. Simpler than avp_human's nuke: no fallout or radiation. Rim conversions come from
 * data-pack JSON ({@link PlasmaConversions}), defaulting to blackstone.
 */
public final class PlasmaDetonationEffects {

    /** Normalized ellipsoid distance beyond which a block is only scorched, not removed. */
    public static double RIM_BAND = 0.93;

    /** Chance that a crater-floor block (air with intact ground beneath) becomes fire instead. */
    public static float FLOOR_FIRE_CHANCE = 0.18F;

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private boolean geometryResolved;

    private int centerX;

    private int centerY;

    private int centerZ;

    private int radiusX;

    private int radiusZ;

    private int radiusYUp;

    private int radiusYDown;

    private double yScaleFactor;

    public void apply(Explosion explosion, BlockPos pos) {
        var level = explosion.level();

        resolveGeometry(explosion);

        var x = pos.getX() - centerX;
        var y = pos.getY() - centerY;
        var z = pos.getZ() - centerZ;
        var horizontal = (double) (x * x) / (radiusX * radiusX) + (double) (z * z) / (radiusZ * radiusZ);
        var verticalRadius = y < 0 ? radiusYDown : radiusYUp;
        var distance = horizontal + (double) (y * y) / (verticalRadius * verticalRadius) * yScaleFactor;
        var state = level.getBlockState(pos);

        if (state.isAir()) {
            return;
        }

        if (distance > RIM_BAND) {
            // What a scorched block becomes comes from PlasmaConversions (unlisted ones go to blackstone); which blocks
            // scorch (half of the solid ones) is decided here.
            if (state.isSolidRender(level, pos) && level.random.nextFloat() < 0.5F) {
                level.setBlock(pos, PlasmaConversions.convert(state, level.random).defaultBlockState(), FLAGS);
                collapsePortalsAround(level, pos, state);
            }

            return;
        }

        // Fire on the crater floor: only there is the block below outside the sphere, giving fire something to sit on.
        var below = pos.below();

        if (
            !insideSphere(below) && level.getBlockState(below).isSolidRender(level, below)
                && level.random.nextFloat() < FLOOR_FIRE_CHANCE
        ) {
            level.setBlock(pos, Blocks.FIRE.defaultBlockState(), FLAGS);
        } else {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
            wakeAdjacentFluid(level, pos);
        }

        collapsePortalsAround(level, pos, state);

        if (level.random.nextInt(48) == 0) {
            spawnParticles(level, pos);
        }
    }

    /**
     * {@link #FLAGS} skips neighbour updates (a full carve with them would stall the server), so water would never fill
     * the crater. Ticking just the fluids touching a newly emptied block lets vanilla's flow cascade on its own.
     */
    private static void wakeAdjacentFluid(ServerLevel level, BlockPos pos) {
        for (var direction : Direction.values()) {
            var neighbor = pos.relative(direction);
            var fluid = level.getFluidState(neighbor);

            if (!fluid.isEmpty()) {
                level.scheduleTick(neighbor, fluid.getType(), fluid.getType().getTickDelay(level));
            }
        }
    }

    private boolean insideSphere(BlockPos pos) {
        var x = pos.getX() - centerX;
        var y = pos.getY() - centerY;
        var z = pos.getZ() - centerZ;
        var verticalRadius = y < 0 ? radiusYDown : radiusYUp;

        return (double) (x * x) / (radiusX * radiusX) + (double) (z * z) / (radiusZ * radiusZ)
            + (double) (y * y) / (verticalRadius * verticalRadius) * yScaleFactor <= RIM_BAND;
    }

    private static void spawnParticles(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.4, 0.4, 0.4, 0.02);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.6, 0.6, 0.6, 0.05);
    }

    private void resolveGeometry(Explosion explosion) {
        if (geometryResolved) {
            return;
        }

        var config = explosion.config();
        var centerPos = config.centerBlockPosition();

        centerX = centerPos.getX();
        centerY = centerPos.getY();
        centerZ = centerPos.getZ();
        radiusX = Math.max(1, config.largestRadius(Direction.Axis.X));
        radiusZ = Math.max(1, config.largestRadius(Direction.Axis.Z));
        radiusYDown = Math.max(1, config.radius(Direction.DOWN));
        radiusYUp = Math.max(1, config.radius(Direction.UP));
        yScaleFactor = (radiusX + radiusZ) / 2.0 / Math.max(radiusYUp, radiusYDown);
        geometryResolved = true;
    }

    /**
     * With no neighbour updates, a nether portal whose obsidian frame was blown away would stay hanging, so obsidian
     * alone gets the normal update and the portal collapses. Same fix as avp_human's quarry.
     */
    private static void collapsePortalsAround(
        net.minecraft.world.level.Level level,
        BlockPos removed,
        net.minecraft.world.level.block.state.BlockState removedState
    ) {
        if (!removedState.is(Blocks.OBSIDIAN)) {
            return;
        }

        for (var direction : net.minecraft.core.Direction.values()) {
            var neighbour = removed.relative(direction);

            if (level.getBlockState(neighbour).is(Blocks.NETHER_PORTAL)) {
                level.neighborShapeChanged(
                    direction.getOpposite(),
                    level.getBlockState(removed),
                    neighbour,
                    removed.immutable(),
                    net.minecraft.world.level.block.Block.UPDATE_ALL,
                    512
                );
            }
        }
    }
}
