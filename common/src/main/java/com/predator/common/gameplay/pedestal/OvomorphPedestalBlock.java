package com.predator.common.gameplay.pedestal;

import com.mojang.serialization.MapCodec;
import com.predator.common.registry.init.PredatorBlockEntityTypes;
import com.predator.compatibility.avp_alien.AVPAlien;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The ovomorph pedestal: a hollow octagon whose lid opens to raise a tied egg inside. 24 px across, so it is a 3x3 of
 * blocks centred on the one clicked; {@link #PART_X} and {@link #PART_Z} are world offsets (centre 1,1) since the
 * octagon does not turn. {@link #FACING} and {@link #DIAGONAL} only turn the model (eight directions, like the
 * sacrificial altar). Power into any of its nine blocks opens it. Loading a tied ovomorph needs avp_alien
 * ({@code compatibility.avp_alien.PedestalEggs} is the only code touching its classes). The centre holds the block
 * entity.
 */
public class OvomorphPedestalBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public static final MapCodec<OvomorphPedestalBlock> CODEC = simpleCodec(OvomorphPedestalBlock::new);

    public static final IntegerProperty PART_X = IntegerProperty.create("part_x", 0, 2);

    public static final IntegerProperty PART_Z = IntegerProperty.create("part_z", 0, 2);

    public static final BooleanProperty DIAGONAL = BooleanProperty.create("diagonal");

    /** The octagon's share of each block, by world offset from the centre (dx, dz in -1..1): index [dx + 1][dz + 1]. */
    private static final VoxelShape[][] SHAPES = {
        { Block.box(15, 0, 15, 16, 16, 16), Block.box(12, 0, 0, 16, 16, 16), Block.box(15, 0, 0, 16, 16, 1) },
        { Block.box(0, 0, 12, 16, 16, 16), Block.box(0, 0, 0, 16, 16, 16), Block.box(0, 0, 0, 16, 16, 4) },
        { Block.box(0, 0, 15, 1, 16, 16), Block.box(0, 0, 0, 4, 16, 16), Block.box(0, 0, 0, 1, 16, 1) }
    };

    public OvomorphPedestalBlock(Properties properties) {
        super(properties);
        // A boolean's first value is true: set the default explicitly, or every pedestal would start diagonal.
        registerDefaultState(
            stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART_X, 1)
                .setValue(PART_Z, 1)
                .setValue(DIAGONAL, false)
        );
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART_X, PART_Z, DIAGONAL);
    }

    /**
     * A structure or a moved ship turns the model and moves each block to a new spot round the centre, so the world
     * offsets turn with it; otherwise every block but the centre would point at the wrong centre.
     */
    @Override
    protected @NotNull BlockState rotate(@NotNull BlockState state, @NotNull net.minecraft.world.level.block.Rotation rotation) {
        int dx = state.getValue(PART_X) - 1, dz = state.getValue(PART_Z) - 1;
        int nx, nz;

        // The same turn as a structure gives a block's position: clockwise sends (x, z) to (-z, x).
        switch (rotation) {
            case CLOCKWISE_90 -> {
                nx = -dz;
                nz = dx;
            }
            case CLOCKWISE_180 -> {
                nx = -dx;
                nz = -dz;
            }
            case COUNTERCLOCKWISE_90 -> {
                nx = dz;
                nz = -dx;
            }
            default -> {
                nx = dx;
                nz = dz;
            }
        }

        return part(state.setValue(FACING, rotation.rotate(state.getValue(FACING))), nx, nz);
    }

    /** As {@link #rotate}; a diagonal (45 degrees clockwise of FACING) mirrors to 45 degrees anticlockwise. */
    @Override
    protected @NotNull BlockState mirror(@NotNull BlockState state, @NotNull net.minecraft.world.level.block.Mirror mirror) {
        int dx = state.getValue(PART_X) - 1, dz = state.getValue(PART_Z) - 1;
        var facing = mirror.mirror(state.getValue(FACING));

        switch (mirror) {
            case LEFT_RIGHT -> dz = -dz;
            case FRONT_BACK -> dx = -dx;
            default -> {
                return state;
            }
        }

        if (state.getValue(DIAGONAL)) {
            facing = facing.getCounterClockWise();
        }

        return part(state.setValue(FACING, facing), dx, dz);
    }

    // Parts

    /**
     * Whether this state is the centre block, which holds the block entity.
     *
     * @param state a state of this block
     * @return true for the centre
     */
    public static boolean isCentre(BlockState state) {
        return state.getValue(PART_X) == 1 && state.getValue(PART_Z) == 1;
    }

    /**
     * The centre block of the pedestal this block belongs to.
     *
     * @param pos   any block of it
     * @param state that block's state
     * @return the centre
     */
    public static BlockPos centreOf(BlockPos pos, BlockState state) {
        return pos.offset(1 - state.getValue(PART_X), 0, 1 - state.getValue(PART_Z));
    }

    private static BlockState part(BlockState centre, int dx, int dz) {
        return centre.setValue(PART_X, dx + 1).setValue(PART_Z, dz + 1);
    }

    // Placement and removal

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // The nearest of eight directions, facing the player, as the altar and statues do. A diagonal keeps the
        // cardinal
        // it sits 45 degrees clockwise of.
        var toPlayer = context.getRotation() + 180.0F;
        var diagonal = Math.floorMod(Math.round(toPlayer / 45.0F), 8) % 2 == 1;
        var facing = Direction.fromYRot(diagonal ? toPlayer - 45.0F : toPlayer);
        var centre = context.getClickedPos();
        var level = context.getLevel();
        var player = context.getPlayer();
        var collision = player == null ? CollisionContext.empty() : CollisionContext.of(player);
        var state = defaultBlockState().setValue(FACING, facing).setValue(DIAGONAL, diagonal);

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }

                var pos = centre.offset(dx, 0, dz);

                if (
                    level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                        || !level.getBlockState(pos).canBeReplaced(context) || !level.isUnobstructed(part(state, dx, dz), pos, collision)
                ) {
                    return null;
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

        if (level.isClientSide) {
            return;
        }

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    level.setBlock(pos.offset(dx, 0, dz), part(state, dx, dz), Block.UPDATE_ALL);
                }
            }
        }

        // Placed onto a powered spot: start open, as if the power had just arrived.
        if (level.getBlockEntity(pos) instanceof OvomorphPedestalBlockEntity pedestal) {
            pedestal.setPowered(isPowered(level, pos));
        }
    }

    @Override
    public @NotNull BlockState playerWillDestroy(
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState state,
        @NotNull Player player
    ) {
        // A part other than the centre broken by hand: the centre's drop is the one the player gets.
        if (!level.isClientSide && !isCentre(state)) {
            var centre = centreOf(pos, state);
            var centreState = level.getBlockState(centre);

            if (centreState.is(this)) {
                if (!player.isCreative() && player.hasCorrectToolForDrops(centreState)) {
                    Block.dropResources(centreState, level, centre, level.getBlockEntity(centre), player, player.getMainHandItem());
                }

                level.setBlock(centre, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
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
        // Not on a move (a Sable ship carries every part and the egg, data included; pistons cannot push pedestals):
        // ejecting or dropping here would duplicate them.
        if (!state.is(newState.getBlock()) && !movedByPiston) {
            // An egg inside is never lost: it comes out, still tied, where the pedestal stood.
            if (
                isCentre(state) && level instanceof ServerLevel serverLevel && level.getBlockEntity(
                    pos
                ) instanceof OvomorphPedestalBlockEntity pedestal
            ) {
                pedestal.ejectEgg(serverLevel);
            }

            // Whichever part went first, the rest go with it, silently: the pedestal drops once, from its centre.
            var centre = centreOf(pos, state);

            // A part other than the origin removed by anything but a player's hand (an explosion, hive carving, a
            // command, another mod) drops the piece from its origin here; the origin then went silently and the piece
            // was lost. The hand path drops it in playerWillDestroy and clears the origin first.
            if (!isCentre(state) && level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                var dropFrom = level.getBlockState(centre);

                if (dropFrom.is(this)) {
                    Block.dropResources(dropFrom, serverLevel, centre, level.getBlockEntity(centre));
                }
            }

            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    var other = centre.offset(dx, 0, dz);

                    if (!other.equals(pos) && level.getBlockState(other).is(this)) {
                        level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                    }
                }
            }
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // Redstone

    /**
     * Whether any of the pedestal's nine blocks has a redstone signal coming in, from underneath or any side.
     *
     * @param level  the level
     * @param centre the pedestal's centre block
     * @return true if any part is powered
     */
    public static boolean isPowered(Level level, BlockPos centre) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (level.hasNeighborSignal(centre.offset(dx, 0, dz))) {
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    protected void neighborChanged(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Block neighbour,
        @NotNull BlockPos neighbourPos,
        boolean movedByPiston
    ) {
        super.neighborChanged(state, level, pos, neighbour, neighbourPos, movedByPiston);

        // Any part's neighbour changed (a redstone block placed or pushed under it, a lever, dust): re-check all nine.
        if (!level.isClientSide) {
            var centre = centreOf(pos, state);

            if (level.getBlockEntity(centre) instanceof OvomorphPedestalBlockEntity pedestal) {
                pedestal.setPowered(isPowered(level, centre));
            }
        }
    }

    // Loading an egg

    @Override
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hit
    ) {
        // Loading needs a carried egg (it rides the player). Holding an item and carrying nothing, the click is left to
        // the item, so a block can be placed against the pedestal.
        if (!player.getMainHandItem().isEmpty() && player.getPassengers().isEmpty()) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (!(level.getBlockEntity(centreOf(pos, state)) instanceof OvomorphPedestalBlockEntity pedestal)) {
            return InteractionResult.PASS;
        }

        // Loading needs avp_alien installed.
        if (!AVPAlien.MOD.isLoaded()) {
            player.displayClientMessage(Component.literal("The pedestal holds an ovomorph - avp_alien is not installed."), true);
            return InteractionResult.CONSUME;
        }

        com.predator.compatibility.avp_alien.PedestalEggs.tryLoad(player, pedestal);
        return InteractionResult.CONSUME;
    }

    // Shape, rendering, block entity

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return SHAPES[state.getValue(PART_X)][state.getValue(PART_Z)];
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        // The parts' models are empty; the centre's block entity draws the pedestal.
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return isCentre(state) ? new OvomorphPedestalBlockEntity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
        @NotNull Level level,
        @NotNull BlockState state,
        @NotNull BlockEntityType<T> type
    ) {
        if (type != PredatorBlockEntityTypes.OVOMORPH_PEDESTAL.get()) {
            return null;
        }

        return (BlockEntityTicker<T>) (BlockEntityTicker<OvomorphPedestalBlockEntity>) (tickLevel, tickPos, tickState, pedestal) -> pedestal
            .tick();
    }
}
