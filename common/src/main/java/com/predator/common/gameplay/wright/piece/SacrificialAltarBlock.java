package com.predator.common.gameplay.wright.piece;

import com.predator.common.gameplay.sacrifice.SacrificeBinding;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Nov 10 - the sacrificial altar, where victims are bound. [stated] "theres a thing called the sacrificial altar lets
 * have that be what they are bound to and the sorcoughogus just be a stone storage thing", and "the altar is what needs
 * to be placeable diagnol". A worshipper, the Chosen or a villager led here on a lead is laid along the altar's slab,
 * bound (see {@link SacrificeBinding}).
 * <p>
 * <b>Layout.</b> Two blocks side by side: the second is to the right of the first as you face the altar's front, so it
 * lies across the player's view. A bound victim lies along it, head on the second block.
 * <p>
 * <b>Diagonal.</b> With {@link #DIAGONAL} set it is turned 45 degrees: its second block is the diagonal neighbour
 * (right and back of the first), the first block draws the whole altar turned 45 degrees about the corner the two share
 * ({@code sacrificial_altar_diag}) and the second is an invisible part. The parent's part logic is static and
 * axis-aligned, so every method that finds, places or removes parts is overridden here for the diagonal case; straight
 * altars go through the parent exactly as before.
 * <p>
 * <b>Use.</b> Right-click with a worshipper or villager on your lead to bind it (the lead comes back); sneak and
 * right-click with an empty hand to release whoever is bound. Breaking the altar releases them too.
 */
public class SacrificialAltarBlock extends WrightPieceBlock {

    public static final BooleanProperty DIAGONAL = BooleanProperty.create("diagonal");

    /** A diagonal altar overhangs its blocks; each of its two blocks holds a centred box of the altar's height. */
    private static final VoxelShape DIAGONAL_SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 16.0D, 15.0D);

    public SacrificialAltarBlock(Properties properties, @Nullable WrightPieceSpec spec) {
        super(properties, spec);
        // A boolean's first value is true: set the default explicitly, or every altar would start diagonal.
        registerDefaultState(defaultBlockState().setValue(DIAGONAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DIAGONAL);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Geometry
    // ---------------------------------------------------------------------------------------------------------------

    /**
     * Whether an altar state is turned diagonally.
     *
     * @param state the state
     * @return true if diagonal
     */
    public static boolean isDiagonal(BlockState state) {
        return state.hasProperty(DIAGONAL) && state.getValue(DIAGONAL);
    }

    /** The diagonal second block, from the first: to the right and back (opposite the facing). */
    private static BlockPos diagonalPart(BlockPos origin, Direction facing) {
        return origin.relative(rightOf(facing)).relative(facing.getOpposite());
    }

    /**
     * The first block of the altar this block belongs to.
     *
     * @param pos   any block of it
     * @param state that block's state
     * @return its first block
     */
    public static BlockPos originOfAny(BlockPos pos, BlockState state) {
        if (!isDiagonal(state)) {
            return WrightPieceBlock.originOf(pos, state);
        }

        var facing = state.getValue(FACING);
        return isOrigin(state) ? pos : pos.relative(rightOf(facing).getOpposite()).relative(facing);
    }

    /**
     * The head block - the second block, where a bound victim's head rests.
     *
     * @param origin the first block
     * @param state  a state of this altar
     * @return the head block
     */
    public static BlockPos headPos(BlockPos origin, BlockState state) {
        var facing = state.getValue(FACING);
        return isDiagonal(state) ? diagonalPart(origin, facing) : origin.relative(rightOf(facing));
    }

    /**
     * The unit vector from foot to head, along the altar.
     *
     * @param state a state of this altar
     * @return foot-to-head, horizontal, length 1
     */
    public static Vec3 headDirection(BlockState state) {
        var facing = state.getValue(FACING);
        var right = SacrificeBinding.unit(rightOf(facing));
        return isDiagonal(state) ? right.add(SacrificeBinding.unit(facing.getOpposite())).normalize() : right;
    }

    @Override
    public List<BlockPos> partPositions(BlockPos pos, BlockState state) {
        if (!isDiagonal(state)) {
            return super.partPositions(pos, state);
        }

        var origin = originOfAny(pos, state);
        return List.of(origin, diagonalPart(origin, state.getValue(FACING)));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Shapes
    // ---------------------------------------------------------------------------------------------------------------

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return isDiagonal(state) ? DIAGONAL_SHAPE : super.getShape(state, level, pos, context);
    }

    @Override
    protected @NotNull VoxelShape getCollisionShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return isDiagonal(state) ? DIAGONAL_SHAPE : super.getCollisionShape(state, level, pos, context);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Placement and removal
    // ---------------------------------------------------------------------------------------------------------------

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // The nearest of eight directions, facing the player (yaw grows clockwise: south 0, west 90, north 180).
        var toPlayer = context.getRotation() + 180.0F;
        var diagonal = Math.floorMod(Math.round(toPlayer / 45.0F), 8) % 2 == 1;

        if (!diagonal) {
            var straight = super.getStateForPlacement(context);
            return straight == null ? null : straight.setValue(DIAGONAL, false);
        }

        var facing = Direction.fromYRot(toPlayer - 45.0F);
        var origin = context.getClickedPos();
        var level = context.getLevel();
        var part = diagonalPart(origin, facing);
        var player = context.getPlayer();
        var collision = player == null ? CollisionContext.empty() : CollisionContext.of(player);
        var state = defaultBlockState().setValue(FACING, facing).setValue(DIAGONAL, true);

        if (
            level.isOutsideBuildHeight(part)
                || !level.getWorldBorder().isWithinBounds(part)
                || !level.getBlockState(part).canBeReplaced(context)
                || !level.isUnobstructed(withPart(state, 1, 0, 0), part, collision)
        ) {
            return null;
        }

        return state;
    }

    @Override
    public void setPlacedBy(
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState state,
        @Nullable LivingEntity placer,
        @NotNull ItemStack stack
    ) {
        if (!isDiagonal(state)) {
            super.setPlacedBy(level, pos, state, placer, stack);
            return;
        }

        if (!level.isClientSide) {
            level.setBlock(diagonalPart(pos, state.getValue(FACING)), withPart(state, 1, 0, 0), Block.UPDATE_ALL);
        }
    }

    @Override
    public @NotNull BlockState playerWillDestroy(
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState state,
        @NotNull Player player
    ) {
        if (!isDiagonal(state)) {
            return super.playerWillDestroy(level, pos, state, player);
        }

        if (!level.isClientSide && !isOrigin(state)) {
            var origin = originOfAny(pos, state);
            var originState = level.getBlockState(origin);

            if (originState.is(this)) {
                if (!player.isCreative()) {
                    Block.dropResources(originState, level, origin, level.getBlockEntity(origin), player, player.getMainHandItem());
                }

                level.setBlock(origin, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }

        // The parent's own part lookup is axis-aligned: show it this block as a first block so it skips it, and runs
        // only vanilla's breaking (particles, sounds, game event).
        return super.playerWillDestroy(level, pos, withPart(state, 0, partY(state), partZ(state)), player);
    }

    @Override
    protected void onRemove(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState newState,
        boolean movedByPiston
    ) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            SacrificeBinding.releaseAll(level, originOfAny(pos, state), state);
        }

        if (!isDiagonal(state)) {
            super.onRemove(state, level, pos, newState, movedByPiston);
            return;
        }

        // Diagonal: the parent's part lookup is axis-aligned and would hit the wrong block - possibly a neighbouring
        // altar - so the other part is removed here instead. The altar has no block entity, so nothing else is left.
        if (!state.is(newState.getBlock())) {
            for (var other : partPositions(pos, state)) {
                if (!other.equals(pos) && level.getBlockState(other).is(this)) {
                    level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                }
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Binding
    // ---------------------------------------------------------------------------------------------------------------

    @Override
    protected @NotNull ItemInteractionResult useItemOn(
        @NotNull ItemStack stack,
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull InteractionHand hand,
        @NotNull BlockHitResult hit
    ) {
        if (tryBind(state, level, pos, player)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hit
    ) {
        if (tryBind(state, level, pos, player)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (player.isShiftKeyDown()) {
            var origin = originOfAny(pos, state);
            var bound = SacrificeBinding.boundOn(level, origin, state);

            if (!bound.isEmpty()) {
                if (!level.isClientSide) {
                    bound.forEach(SacrificeBinding::release);
                }

                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }

        return super.useWithoutItem(state, level, pos, player, hit);
    }

    /** Binds the player's leashed worshipper or villager here, if they have one and the altar is free. */
    private boolean tryBind(BlockState state, Level level, BlockPos pos, Player player) {
        var mob = SacrificeBinding.leashedBindable(player);

        if (mob == null) {
            return false;
        }

        var origin = originOfAny(pos, state);

        if (!SacrificeBinding.boundOn(level, origin, state).isEmpty()) {
            return false;
        }

        if (!level.isClientSide) {
            SacrificeBinding.bind(player, mob, origin, state);
        }

        return true;
    }
}
