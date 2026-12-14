package com.predator.common.gameplay.statue;

import com.mojang.serialization.MapCodec;
import com.predator.common.registry.init.PredatorDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A Mason statue: one block per kind, in parts 1x1 or 2x2 across and 1 to 4 tall, growing right ({@code part_x}), up
 * ({@code part_y}) and back ({@code part_z}) from the placed origin. Placement fails if any part's space is taken. Only
 * the origin has a block entity and draws the statue; breaking any part breaks the whole, dropping once. An empty-hand
 * right click flips {@code mirrored}, for a pair either side of a doorway.
 */
public class StatueBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public static final MapCodec<StatueBlock> CODEC = simpleCodec(properties -> new StatueBlock(properties, StatueKind.GUARDIAN_STATUE));

    public static final IntegerProperty PART_X = IntegerProperty.create("part_x", 0, 1);

    public static final IntegerProperty PART_Y = IntegerProperty.create("part_y", 0, 3);

    public static final IntegerProperty PART_Z = IntegerProperty.create("part_z", 0, 1);

    public static final BooleanProperty MIRRORED = BooleanProperty.create("mirrored");

    /**
     * When set, the statue faces 45 degrees clockwise of {@link #FACING}. Only the model turns, so its base overhangs
     * the blocks by 3 px (1x1) to 7 px (2x2).
     */
    public static final BooleanProperty DIAGONAL = BooleanProperty.create("diagonal");

    /** A part on the ground: the plinth and the figure's base. */
    private static final VoxelShape BOTTOM = Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(3, 3, 3, 13, 16, 13));

    /** A part above the ground: the figure, narrower than the block so it can be walked close to. */
    private static final VoxelShape UPPER = Block.box(3, 0, 3, 13, 16, 13);

    private final StatueKind kind;

    public StatueBlock(Properties properties, StatueKind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(
            stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART_X, 0)
                .setValue(PART_Y, 0)
                .setValue(PART_Z, 0)
                .setValue(MIRRORED, false)
                .setValue(DIAGONAL, false)
        );
    }

    public StatueKind kind() {
        return kind;
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART_X, PART_Y, PART_Z, MIRRORED, DIAGONAL);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Parts
    // ---------------------------------------------------------------------------------------------------------------

    public static boolean isOrigin(BlockState state) {
        return state.getValue(PART_X) == 0 && state.getValue(PART_Y) == 0 && state.getValue(PART_Z) == 0;
    }

    /** The direction "to the right" of the statue as you face it - where part_x grows. */
    public static Direction rightOf(Direction facing) {
        return facing.getClockWise();
    }

    public static BlockPos originOf(BlockPos pos, BlockState state) {
        var facing = state.getValue(FACING);
        return pos.relative(rightOf(facing), -state.getValue(PART_X))
            .below(state.getValue(PART_Y))
            .relative(facing.getOpposite(), -state.getValue(PART_Z));
    }

    private static BlockPos partPos(BlockPos origin, Direction facing, int x, int y, int z) {
        return origin.relative(rightOf(facing), x).above(y).relative(facing.getOpposite(), z);
    }

    private BlockState part(BlockState origin, int x, int y, int z) {
        return origin.setValue(PART_X, x).setValue(PART_Y, y).setValue(PART_Z, z);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // The nearest of eight directions, facing the player. A diagonal keeps the cardinal it sits 45 degrees
        // clockwise of (yaw grows clockwise: south 0, west 90, north 180, east 270).
        var toPlayer = context.getRotation() + 180.0F;
        var diagonal = Math.floorMod(Math.round(toPlayer / 45.0F), 8) % 2 == 1;
        var facing = Direction.fromYRot(diagonal ? toPlayer - 45.0F : toPlayer);
        var origin = context.getClickedPos();
        var level = context.getLevel();
        var player = context.getPlayer();
        var collision = player == null ? CollisionContext.empty() : CollisionContext.of(player);
        var state = defaultBlockState().setValue(FACING, facing).setValue(DIAGONAL, diagonal);

        for (int x = 0; x < kind.width(); x++) {
            for (int y = 0; y < kind.height(); y++) {
                for (int z = 0; z < kind.width(); z++) {
                    if (x == 0 && y == 0 && z == 0) {
                        continue;
                    }

                    var pos = partPos(origin, facing, x, y, z);

                    if (
                        level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                            || !level.getBlockState(pos).canBeReplaced(context) || !level.isUnobstructed(
                                part(state, x, y, z),
                                pos,
                                collision
                            )
                    ) {
                        return null;
                    }
                }
            }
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
        super.setPlacedBy(level, pos, state, placer, stack);

        if (level.getBlockEntity(pos) instanceof StatueBlockEntity statue) {
            statue.setReplica(StatueReplica.byId(stack.getOrDefault(PredatorDataComponents.STATUE_REPLICA.get(), StatueReplica.IRON.id())));
        }

        if (level.isClientSide) {
            return;
        }

        var facing = state.getValue(FACING);

        for (int x = 0; x < kind.width(); x++) {
            for (int y = 0; y < kind.height(); y++) {
                for (int z = 0; z < kind.width(); z++) {
                    if (x != 0 || y != 0 || z != 0) {
                        level.setBlock(partPos(pos, facing, x, y, z), part(state, x, y, z), Block.UPDATE_ALL);
                    }
                }
            }
        }
    }

    @Override
    public @NotNull BlockState playerWillDestroy(
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState state,
        @NotNull Player player
    ) {
        // A part other than the origin broken by hand: the origin's drop (with its replica) is the one the player gets.
        if (!level.isClientSide && !isOrigin(state)) {
            var origin = originOf(pos, state);
            var originState = level.getBlockState(origin);

            if (originState.is(this)) {
                if (!player.isCreative() && player.hasCorrectToolForDrops(originState)) {
                    Block.dropResources(originState, level, origin, level.getBlockEntity(origin), player, player.getMainHandItem());
                }

                level.setBlock(origin, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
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
        // Not on a move (a Sable ship carries every part, data included; pistons cannot push statues): dropping or
        // clearing parts here would duplicate the statue.
        if (!state.is(newState.getBlock()) && !movedByPiston) {
            // Whichever part went first, the rest go with it, silently: the statue drops once, from its origin.
            var origin = originOf(pos, state);
            var facing = state.getValue(FACING);

            // A part other than the origin removed by anything but a player's hand (an explosion, hive carving, a
            // command, another mod) drops the piece from its origin here; the origin then went silently and the piece
            // was lost. The hand path drops it in playerWillDestroy and clears the origin first.
            if (!isOrigin(state) && level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                var dropFrom = level.getBlockState(origin);

                if (dropFrom.is(this)) {
                    Block.dropResources(dropFrom, serverLevel, origin, level.getBlockEntity(origin));
                }
            }

            for (int x = 0; x < kind.width(); x++) {
                for (int y = 0; y < kind.height(); y++) {
                    for (int z = 0; z < kind.width(); z++) {
                        var other = partPos(origin, facing, x, y, z);

                        if (!other.equals(pos) && level.getBlockState(other).is(this)) {
                            level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                        }
                    }
                }
            }
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hit
    ) {
        // Empty hand only: with an item in hand the click places it (a block against the statue) instead.
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        var origin = originOf(pos, state);
        var facing = state.getValue(FACING);
        var mirrored = !state.getValue(MIRRORED);

        for (int x = 0; x < kind.width(); x++) {
            for (int y = 0; y < kind.height(); y++) {
                for (int z = 0; z < kind.width(); z++) {
                    var other = partPos(origin, facing, x, y, z);
                    var otherState = level.getBlockState(other);

                    if (otherState.is(this)) {
                        level.setBlock(other, otherState.setValue(MIRRORED, mirrored), Block.UPDATE_ALL);
                    }
                }
            }
        }

        level.playSound(null, pos, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.8F, 1.0F);
        return InteractionResult.CONSUME;
    }

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return state.getValue(PART_Y) == 0 ? BOTTOM : UPPER;
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        // The parts' models are empty; the origin's block entity draws the statue.
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return isOrigin(state) ? new StatueBlockEntity(pos, state) : null;
    }
}
