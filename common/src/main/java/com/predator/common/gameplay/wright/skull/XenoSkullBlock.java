package com.predator.common.gameplay.wright.skull;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A xeno skull set on the floor, turned to any of the 16 directions a vanilla head can face. Drawn by its block entity
 * renderer from the caste's head model; the block itself has no baked model.
 */
public class XenoSkullBlock extends BaseEntityBlock {

    public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;

    private final XenoSkullCaste caste;

    private final VoxelShape shape;

    public XenoSkullBlock(XenoSkullCaste caste, Properties properties) {
        super(properties);
        this.caste = caste;
        // The collision box stays inside the block however big the skull: a queen skull is far bigger than a block,
        // and a full-size box would let it be stood on in mid-air.
        var height = Math.min(16.0D, Math.max(6.0D, caste.height()));
        this.shape = Block.box(3, 0, 3, 13, height, 13);
        registerDefaultState(stateDefinition.any().setValue(ROTATION, 0));
    }

    public XenoSkullCaste caste() {
        return caste;
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        // Not data-driven: the caste is fixed per registered block.
        return simpleCodec(properties -> new XenoSkullBlock(caste, properties));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROTATION);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // As vanilla's SkullBlock: the skull faces the player who placed it.
        return defaultBlockState().setValue(ROTATION, RotationSegment.convertToSegment(context.getRotation() + 180.0F));
    }

    @Override
    protected @NotNull BlockState rotate(@NotNull BlockState state, @NotNull Rotation rotation) {
        return state.setValue(ROTATION, rotation.rotate(state.getValue(ROTATION), RotationSegment.getMaxSegmentIndex() + 1));
    }

    @Override
    protected @NotNull BlockState mirror(@NotNull BlockState state, @NotNull Mirror mirror) {
        return state.setValue(ROTATION, mirror.mirror(state.getValue(ROTATION), RotationSegment.getMaxSegmentIndex() + 1));
    }

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return shape;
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
