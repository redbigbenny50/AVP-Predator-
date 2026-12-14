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
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The Arena Altar: 3 wide, 1 deep, its front (the steps) facing the area that becomes the arena. Part 0 carries the
 * right brazier (start choosing the border), part 2 the left (finish), part 1 the centre and the block entity.
 * Unbreakable while its arena's fight runs; otherwise breaking any part breaks the altar (one drop) and undoes its
 * arena.
 */
public class ArenaAltarBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public static final MapCodec<ArenaAltarBlock> CODEC = simpleCodec(ArenaAltarBlock::new);

    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);

    public static final EnumProperty<ArenaStage> STAGE = EnumProperty.create("stage", ArenaStage.class);

    public static final int RIGHT = 0;

    public static final int CENTER = 1;

    public static final int LEFT = 2;

    public ArenaAltarBlock(Properties properties) {
        super(properties);
        registerDefaultState(
            stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, CENTER).setValue(STAGE, ArenaStage.IDLE)
        );
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, STAGE);
    }

    /** A mirror swaps left and right, so the side parts swap too; the centre, which holds the block entity, stays. */
    @Override
    protected @NotNull BlockState mirror(@NotNull BlockState state, @NotNull net.minecraft.world.level.block.Mirror mirror) {
        if (mirror == net.minecraft.world.level.block.Mirror.NONE) {
            return state;
        }

        return state.setValue(FACING, mirror.mirror(state.getValue(FACING))).setValue(PART, LEFT - state.getValue(PART));
    }

    /** {@return the position of {@code part} for an altar whose centre is {@code center}} */
    public static BlockPos partPos(BlockPos center, Direction facing, int part) {
        return center.relative(facing.getClockWise(), part - CENTER);
    }

    /**
     * The right-hand brazier smokes while its orange flame burns (choosing the border); the green glow once complete
     * has no flame.
     */
    @Override
    public void animateTick(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        super.animateTick(state, level, pos, random);

        if (state.getValue(PART) == RIGHT && state.getValue(STAGE) == ArenaStage.SELECTING) {
            // The flame (altar_right_orange) is 8px wide and tops out 2 blocks above this part, centred.
            PieceSmoke.emit(level, pos.getX() + 0.5D, pos.getY() + 2.0D, pos.getZ() + 0.5D, 8.0D, random);
        }
    }

    public static BlockPos centerOf(BlockPos pos, BlockState state) {
        return pos.relative(state.getValue(FACING).getClockWise(), CENTER - state.getValue(PART));
    }

    /** Whether {@code pos} is one of the three blocks of the altar centred at {@code center} (either orientation). */
    public static boolean isPartOf(BlockPos center, BlockPos pos) {
        return pos.getY() == center.getY() && Math.abs(pos.getX() - center.getX()) + Math.abs(pos.getZ() - center.getZ()) <= 1
            && (pos.getX() == center.getX() || pos.getZ() == center.getZ());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Its front faces the player, who stands where the arena will be.
        var facing = context.getHorizontalDirection().getOpposite();
        var level = context.getLevel();

        for (var part : new int[] { RIGHT, LEFT }) {
            var pos = partPos(context.getClickedPos(), facing, part);

            if (!level.getBlockState(pos).canBeReplaced(context) || level.isOutsideBuildHeight(pos)) {
                return null;
            }
        }

        return defaultBlockState().setValue(FACING, facing);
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
            // The player who places an altar owns it.
            if (placer instanceof Player player && level.getBlockEntity(pos) instanceof ArenaAltarBlockEntity altar) {
                altar.setOwner(player.getUUID());
            }

            for (var part : new int[] { RIGHT, LEFT }) {
                level.setBlock(partPos(pos, state.getValue(FACING), part), state.setValue(PART, part), Block.UPDATE_ALL);
            }
        }
    }

    /** Every part takes the new stage (the braziers' flames follow it). */
    public static void setStage(Level level, BlockPos center, ArenaStage stage) {
        var state = level.getBlockState(center);

        if (!(state.getBlock() instanceof ArenaAltarBlock)) {
            return;
        }

        for (int part = RIGHT; part <= LEFT; part++) {
            var pos = partPos(center, state.getValue(FACING), part);
            var partState = level.getBlockState(pos);

            if (partState.getBlock() instanceof ArenaAltarBlock && partState.getValue(STAGE) != stage) {
                level.setBlock(pos, partState.setValue(STAGE, stage), Block.UPDATE_ALL);
            }
        }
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
            var center = centerOf(pos, state);

            switch (state.getValue(PART)) {
                case RIGHT -> ArenaSetup.start(level, center, player);
                case LEFT -> ArenaSetup.finish(level, center, player);
                default -> ArenaSetup.status(level, center, player);
            }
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
        // Nothing of an arena can be broken while its fight runs.
        return level instanceof Level real && ArenaManager.locked(real, pos) ? 0.0F : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public @NotNull BlockState playerWillDestroy(
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState state,
        @NotNull Player player
    ) {
        // A side part broken by hand: the centre's drop is the one the player gets.
        if (!level.isClientSide && state.getValue(PART) != CENTER) {
            var center = centerOf(pos, state);
            var centerState = level.getBlockState(center);

            if (centerState.is(this)) {
                if (!player.isCreative() && player.hasCorrectToolForDrops(centerState)) {
                    Block.dropResources(centerState, level, center, level.getBlockEntity(center), player, player.getMainHandItem());
                }

                level.setBlock(center, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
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
            var center = centerOf(pos, state);

            if (state.getValue(PART) == CENTER) {
                ArenaSetup.altarRemoved(level, center, level.getBlockEntity(center) instanceof ArenaAltarBlockEntity altar ? altar : null);
            }

            // A part other than the origin removed by anything but a player's hand (an explosion, hive carving, a
            // command, another mod) drops the piece from its origin here; the origin then went silently and the piece
            // was lost. The hand path drops it in playerWillDestroy and clears the origin first.
            // Not on a move (a Sable ship carries every part, data included): no drop and no clearing, or the altar
            // would be duplicated. Pistons cannot push the altar.
            if (!movedByPiston && state.getValue(PART) != CENTER && level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                var dropFrom = level.getBlockState(center);

                if (dropFrom.is(this)) {
                    Block.dropResources(dropFrom, serverLevel, center, level.getBlockEntity(center));
                }
            }

            for (int part = RIGHT; part <= LEFT && !movedByPiston; part++) {
                var other = partPos(center, state.getValue(FACING), part);

                if (!other.equals(pos) && level.getBlockState(other).is(this)) {
                    level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                }
            }
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return state.getValue(PART) == CENTER ? new ArenaAltarBlockEntity(pos, state) : null;
    }
}
