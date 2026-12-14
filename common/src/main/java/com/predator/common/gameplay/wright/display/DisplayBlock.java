package com.predator.common.gameplay.wright.display;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A Wright Table display piece: a holder players put items on (skull rack, biomask stand, weapon rack) or a relic that
 * shows its own (crossed combisticks, gauntlet relic, battleaxe stand, hand caster shrine). Bigger pieces are built
 * from parts like a bed ({@link #PART_X} to the right, {@link #PART_Y} up); only the origin part draws, holds the block
 * entity and drops the item. Breaking any part breaks the whole piece, dropping once.
 */
public class DisplayBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public static final IntegerProperty PART_X = IntegerProperty.create("part_x", 0, 1);

    public static final IntegerProperty PART_Y = IntegerProperty.create("part_y", 0, 1);

    private final DisplayLayout layout;

    /** The outline as authored, facing north (kept for the codec). */
    private final VoxelShape shape;

    /** The outline turned for each facing, the same way the blockstate turns the model. */
    private final java.util.Map<Direction, VoxelShape> shapes = new java.util.EnumMap<>(Direction.class);

    public DisplayBlock(DisplayLayout layout, VoxelShape shape, Properties properties) {
        super(properties);
        this.layout = layout;
        this.shape = shape;

        for (var direction : Direction.Plane.HORIZONTAL) {
            shapes.put(direction, rotated(shape, direction));
        }

        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART_X, 0).setValue(PART_Y, 0));
    }

    public DisplayLayout layout() {
        return layout;
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(properties -> new DisplayBlock(layout, shape, properties));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART_X, PART_Y);
    }

    /** A structure or a moved ship turns the piece with it; the parts stay to its right, as the right turns too. */
    @Override
    protected @NotNull BlockState rotate(@NotNull BlockState state, @NotNull net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    /**
     * A mirror swaps left and right, so a piece wider than one block would find its parts on the wrong side. Only the
     * origin holds the items, so the parts cannot be renumbered; a wide piece turns to face the other way instead,
     * which puts its parts back on its right and keeps it whole.
     */
    @Override
    protected @NotNull BlockState mirror(@NotNull BlockState state, @NotNull net.minecraft.world.level.block.Mirror mirror) {
        var facing = mirror.mirror(state.getValue(FACING));

        if (layout.width() > 1 && mirror != net.minecraft.world.level.block.Mirror.NONE) {
            facing = facing.getOpposite();
        }

        return state.setValue(FACING, facing);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Parts
    // ---------------------------------------------------------------------------------------------------------------

    /** The direction "to the right" of the piece as you face its front - where part_x grows. */
    public static Direction rightOf(Direction facing) {
        // The model's +x side: east for a north-facing piece, west for a south-facing one.
        return facing.getClockWise();
    }

    public static boolean isOrigin(BlockState state) {
        return state.getValue(PART_X) == 0 && state.getValue(PART_Y) == 0;
    }

    public static BlockPos originOf(BlockPos pos, BlockState state) {
        return pos.relative(rightOf(state.getValue(FACING)), -state.getValue(PART_X)).below(state.getValue(PART_Y));
    }

    private BlockPos partPos(BlockPos origin, Direction facing, int x, int y) {
        return origin.relative(rightOf(facing), x).above(y);
    }

    /** Which way a piece placed by this click faces. Floor pieces face the player; wall pieces override this. */
    protected Direction placementFacing(BlockPlaceContext context) {
        return context.getHorizontalDirection().getOpposite();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var facing = placementFacing(context);
        var origin = context.getClickedPos();
        var level = context.getLevel();
        var player = context.getPlayer();
        // Every extra part gets the checks vanilla's BlockItem runs on the clicked block: loaded, replaceable, not
        // inside a player or mob.
        var collision = player == null ? CollisionContext.empty() : CollisionContext.of(player);

        for (int x = 0; x < layout.width(); x++) {
            for (int y = 0; y < layout.height(); y++) {
                if (x == 0 && y == 0) {
                    continue;
                }

                var pos = partPos(origin, facing, x, y);
                var partState = defaultBlockState().setValue(FACING, facing).setValue(PART_X, x).setValue(PART_Y, y);

                if (
                    level.isOutsideBuildHeight(pos)
                        || !level.getWorldBorder().isWithinBounds(pos)
                        || !level.getBlockState(pos).canBeReplaced(context)
                        || !level.isUnobstructed(partState, pos, collision)
                ) {
                    return null;
                }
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

        if (level.isClientSide) {
            return;
        }

        var facing = state.getValue(FACING);

        for (int x = 0; x < layout.width(); x++) {
            for (int y = 0; y < layout.height(); y++) {
                if (x != 0 || y != 0) {
                    level.setBlock(partPos(pos, facing, x, y), state.setValue(PART_X, x).setValue(PART_Y, y), Block.UPDATE_ALL);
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
        // A non-origin part broken by hand: drop the origin's item here (not in creative), then the origin goes without
        // dropping again.
        if (!level.isClientSide && !isOrigin(state)) {
            var origin = originOf(pos, state);
            var originState = level.getBlockState(origin);

            if (originState.is(this)) {
                if (!player.isCreative() && player.hasCorrectToolForDrops(originState)) {
                    Block.dropResources(originState, level, origin, level.getBlockEntity(origin), player, player.getMainHandItem());
                }

                level.setBlock(
                    origin,
                    net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                    Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS
                );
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
        // Carried whole by a mover (a Sable ship): every part and the items travel with their data, so nothing drops or
        // is cleared. A vanilla piston pushing a part leaves a moving-piston block behind and still breaks the display.
        var carried = movedByPiston && !newState.is(net.minecraft.world.level.block.Blocks.MOVING_PISTON);

        if (!state.is(newState.getBlock()) && !carried) {
            var origin = originOf(pos, state);

            if (isOrigin(state) && level.getBlockEntity(pos) instanceof DisplayBlockEntity display) {
                // The items players put on it come off with it.
                display.items().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
            }

            // Whichever part went first, the rest go with it, silently (the piece drops once, from its origin).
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

            for (int x = 0; x < layout.width(); x++) {
                for (int y = 0; y < layout.height(); y++) {
                    var other = partPos(origin, facing, x, y);

                    if (!other.equals(pos) && level.getBlockState(other).is(this)) {
                        level.setBlock(
                            other,
                            net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                            Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS
                        );
                    }
                }
            }
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean canSurvive(@NotNull BlockState state, @NotNull LevelReader level, @NotNull BlockPos pos) {
        return true;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Using it: put an accepted item on, take the last one back with an empty hand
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
        if (layout.isRelic() || layout.accepts() == null || !stack.is(layout.accepts())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (!(level.getBlockEntity(originOf(pos, state)) instanceof DisplayBlockEntity display) || !display.hasRoom()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (!level.isClientSide) {
            display.add(stack.copyWithCount(1));
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hit
    ) {
        // Empty hand only: vanilla falls through to here with the item still held after a PASS above.
        if (layout.isRelic() || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }

        if (!(level.getBlockEntity(originOf(pos, state)) instanceof DisplayBlockEntity display) || display.isEmpty()) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide) {
            var taken = display.takeLast();

            if (!player.getInventory().add(taken)) {
                player.drop(taken, false);
            }

            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // ---------------------------------------------------------------------------------------------------------------

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return shapes.get(state.getValue(FACING));
    }

    /** Turns a north-facing shape about the block centre, clockwise for east, as the blockstate's y rotation does. */
    private static VoxelShape rotated(VoxelShape north, Direction facing) {
        if (facing == Direction.NORTH) {
            return north;
        }

        var turned = net.minecraft.world.phys.shapes.Shapes.empty();

        for (var box : north.toAabbs()) {
            var part = switch (facing) {
                case EAST -> net.minecraft.world.phys.shapes.Shapes.box(1 - box.maxZ, box.minY, box.minX, 1 - box.minZ, box.maxY, box.maxX);
                case SOUTH -> net.minecraft.world.phys.shapes.Shapes.box(
                    1 - box.maxX,
                    box.minY,
                    1 - box.maxZ,
                    1 - box.minX,
                    box.maxY,
                    1 - box.minZ
                );
                default -> net.minecraft.world.phys.shapes.Shapes.box(box.minZ, box.minY, 1 - box.maxX, box.maxZ, box.maxY, 1 - box.minX);
            };
            turned = net.minecraft.world.phys.shapes.Shapes.or(turned, part);
        }

        return turned.optimize();
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        // The origin draws the whole model; the other parts draw nothing (their blockstate points at an empty model
        // too).
        return isOrigin(state) ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return isOrigin(state) ? new DisplayBlockEntity(pos, state) : null;
    }
}
