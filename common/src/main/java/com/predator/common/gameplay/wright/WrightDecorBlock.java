package com.predator.common.gameplay.wright;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Map;

/**
 * A Wright Table furniture piece: a static model that faces one of four directions.
 * <p>
 * The model is authored facing NORTH (its front on the -Z side). A floor piece faces the player who places it. A
 * {@link #wall} piece hangs on the face that was clicked, its back against that wall; clicking the top or bottom of a
 * block falls back to facing the player.
 * <p>
 * The outline and collision box is the model's own bounding box (from the exported model), rotated per facing.
 */
public class WrightDecorBlock extends HorizontalDirectionalBlock {

    /**
     * ⚠ Only used by the block codec, which this mod never serialises; a decor block is always built through its
     * constructor with a real shape. The codec exists because {@link HorizontalDirectionalBlock} requires one.
     */
    public static final MapCodec<WrightDecorBlock> CODEC = simpleCodec(
        properties -> new WrightDecorBlock(properties, false, 0, 0, 0, 16, 16, 16)
    );

    private final boolean wall;

    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    /**
     * @param wall true for a piece that hangs on a wall
     * @param minX the model's bounding box in pixels, authored facing north (as exported)
     */
    public WrightDecorBlock(
        Properties properties,
        boolean wall,
        double minX,
        double minY,
        double minZ,
        double maxX,
        double maxY,
        double maxZ
    ) {
        super(properties);
        this.wall = wall;
        // Collision never leaves the block space: anything a model draws above 16px (a skull on a board) is
        // decoration only, so the box is clamped to the block.
        var y0 = Math.max(0, minY);
        var y1 = Math.min(16, maxY);

        for (var direction : Direction.Plane.HORIZONTAL) {
            shapes.put(direction, rotated(direction, minX, y0, minZ, maxX, y1, maxZ));
        }

        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** Rotates the north-facing box about the block centre, the same way the blockstate rotates the model. */
    private static VoxelShape rotated(Direction facing, double x0, double y0, double z0, double x1, double y1, double z1) {
        return switch (facing) {
            case EAST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
            case SOUTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
            case WEST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
            default -> Block.box(x0, y0, z0, x1, y1, z1);
        };
    }

    public boolean isWallPiece() {
        return wall;
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (wall && context.getClickedFace().getAxis().isHorizontal()) {
            // Clicked the side of a block: the piece's back goes against it, so it faces the way the face points.
            return defaultBlockState().setValue(FACING, context.getClickedFace());
        }

        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        var shape = shapes.get(state.getValue(FACING));
        return shape == null ? Shapes.block() : shape;
    }
}
