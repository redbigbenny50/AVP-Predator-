package com.predator.common.gameplay.wright.skull;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * A xeno skull hung on a wall, back flush to the wall and face out along {@link #FACING}. Placed by the floor skull's
 * item. FACING is {@link HorizontalDirectionalBlock#FACING} because BLib's block renderer turns the model by it.
 */
public class XenoWallSkullBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private final XenoSkullCaste caste;

    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    public XenoWallSkullBlock(XenoSkullCaste caste, Properties properties) {
        super(properties);
        this.caste = caste;
        var height = Math.min(12.0D, Math.max(6.0D, caste.height()));
        var y0 = (16.0D - height) / 2.0D;
        // A slab against the wall the skull hangs on: FACING points away from that wall.
        shapes.put(Direction.NORTH, Block.box(3, y0, 8, 13, y0 + height, 16));
        shapes.put(Direction.SOUTH, Block.box(3, y0, 0, 13, y0 + height, 8));
        shapes.put(Direction.WEST, Block.box(8, y0, 3, 16, y0 + height, 13));
        shapes.put(Direction.EAST, Block.box(0, y0, 3, 8, y0 + height, 13));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public XenoSkullCaste caste() {
        return caste;
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(properties -> new XenoWallSkullBlock(caste, properties));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // As vanilla's WallSkullBlock: a horizontal look direction with a solid block behind names the wall; the skull
        // faces away. With no wall there the item places the floor skull (it used to hang a wall skull in mid-air).
        var level = context.getLevel();
        var pos = context.getClickedPos();

        for (var direction : context.getNearestLookingDirections()) {
            if (direction.getAxis().isHorizontal() && !level.getBlockState(pos.relative(direction)).canBeReplaced(context)) {
                return defaultBlockState().setValue(FACING, direction.getOpposite());
            }
        }

        return null;
    }

    @Override
    protected @NotNull BlockState rotate(@NotNull BlockState state, @NotNull Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected @NotNull BlockState mirror(@NotNull BlockState state, @NotNull Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return shapes.get(state.getValue(FACING));
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new XenoSkullBlockEntity(pos, state);
    }
}
