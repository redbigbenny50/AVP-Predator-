package com.predator.common.gameplay.arena;

import com.mojang.serialization.MapCodec;
import com.predator.common.gameplay.wright.piece.PieceSmoke;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * An Arena Totem: a 2-tall bone-and-feather staff with a skull. Right-clicked while its altar's border is being chosen,
 * it joins the border (glows orange); once the arena is complete it glows green. The lower half is its position.
 */
public class ArenaTotemBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<ArenaTotemBlock> CODEC = simpleCodec(ArenaTotemBlock::new);

    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    public static final EnumProperty<TotemGlow> GLOW = EnumProperty.create("glow", TotemGlow.class);

    private static final VoxelShape LOWER = Block.box(5, 0, 5, 11, 16, 11);

    private static final VoxelShape UPPER = Block.box(3, 0, 3, 13, 15, 13);

    public ArenaTotemBlock(Properties properties) {
        super(properties);
        registerDefaultState(
            stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER).setValue(GLOW, TotemGlow.UNLIT)
        );
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, GLOW);
    }

    /** The skull's candle burns while the totem glows orange, so it smokes like a small flame (green has no flame). */
    @Override
    public void animateTick(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        super.animateTick(state, level, pos, random);

        if (state.getValue(HALF) == DoubleBlockHalf.UPPER && state.getValue(GLOW) == TotemGlow.ORANGE) {
            // The flame tops out at the top of the upper half, centred (totem_upper_orange).
            PieceSmoke.emit(level, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 2.0D, random);
        }
    }

    public static BlockPos lowerOf(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    /** Both halves take the glow. */
    public static void setGlow(Level level, BlockPos lower, TotemGlow glow) {
        for (var pos : new BlockPos[] { lower, lower.above() }) {
            var state = level.getBlockState(pos);

            if (state.getBlock() instanceof ArenaTotemBlock && state.getValue(GLOW) != glow) {
                level.setBlock(pos, state.setValue(GLOW, glow), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var above = context.getClickedPos().above();

        if (context.getLevel().isOutsideBuildHeight(above) || !context.getLevel().getBlockState(above).canBeReplaced(context)) {
            return null;
        }

        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState state,
        @Nullable LivingEntity placer,
        @NotNull ItemStack stack
    ) {
        super.setPlacedBy(level, pos, state, placer, stack);

        if (!level.isClientSide) {
            level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        }
    }

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? LOWER : UPPER;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hit
    ) {
        if (!level.isClientSide) {
            ArenaSetup.totemClicked(level, lowerOf(pos, state), player);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected float getDestroyProgress(
        @NotNull BlockState state,
        @NotNull Player player,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos
    ) {
        return level instanceof Level real && ArenaManager.locked(real, pos) ? 0.0F : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public @NotNull BlockState playerWillDestroy(
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState state,
        @NotNull Player player
    ) {
        if (!level.isClientSide && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            var lower = pos.below();
            var lowerState = level.getBlockState(lower);

            if (lowerState.is(this)) {
                if (!player.isCreative() && player.hasCorrectToolForDrops(lowerState)) {
                    Block.dropResources(lowerState, level, lower, null, player, player.getMainHandItem());
                }

                level.setBlock(lower, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }

        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState newState,
        boolean movedByPiston
    ) {
        if (!state.is(newState.getBlock())) {
            var lower = lowerOf(pos, state);
            var other = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();

            // A part other than the origin removed by anything but a player's hand (an explosion, hive carving, a
            // command, another mod) drops the piece from its origin here; the origin then went silently and the piece
            // was lost. The hand path drops it in playerWillDestroy and clears the origin first.
            // Not on a move (a Sable ship carries both halves): no drop and no clearing, or the totem would be
            // duplicated. Pistons cannot push totems.
            if (
                !movedByPiston && state.getValue(HALF) != DoubleBlockHalf.LOWER
                    && level instanceof net.minecraft.server.level.ServerLevel serverLevel
            ) {
                var dropFrom = level.getBlockState(lower);

                if (dropFrom.is(this)) {
                    Block.dropResources(dropFrom, serverLevel, lower, null);
                }
            }

            if (!movedByPiston && level.getBlockState(other).is(this)) {
                level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }

            if (state.getValue(HALF) == DoubleBlockHalf.LOWER) {
                ArenaSetup.totemRemoved(level, lower);
            }
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
