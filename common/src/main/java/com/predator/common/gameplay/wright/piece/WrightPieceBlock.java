package com.predator.common.gameplay.wright.piece;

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
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A stone or ornate Wright Table piece; its {@link WrightPieceSpec} decides size (up to 3 x 3 x 2, growing right, up
 * and back), walk-through openings, seats, storage, beds, light, mirroring, hanging and water. Breaking any part breaks
 * the whole piece, dropping once from its origin. Each piece has only the part and mirror states it needs, so read them
 * through {@link #partX(BlockState)}, {@link #mirrored(BlockState)}, {@link #withPart(BlockState, int, int, int)} and
 * friends, never a property directly.
 */
public class WrightPieceBlock extends HorizontalDirectionalBlock {

    /** {@code part_x} for pieces 2 and 3 blocks wide: index n holds 0..n-1. Narrower pieces have no such state. */
    private static final IntegerProperty[] PART_X_BY_SIZE = {
        null,
        null,
        IntegerProperty.create("part_x", 0, 1),
        IntegerProperty.create("part_x", 0, 2) };

    private static final IntegerProperty[] PART_Y_BY_SIZE = {
        null,
        null,
        IntegerProperty.create("part_y", 0, 1),
        IntegerProperty.create("part_y", 0, 2) };

    private static final IntegerProperty[] PART_Z_BY_SIZE = { null, null, IntegerProperty.create("part_z", 0, 1) };

    private static final BooleanProperty MIRRORED = BooleanProperty.create("mirrored");

    /**
     * The spec of the piece being constructed on this thread. Vanilla builds a block's state definition inside the
     * Block constructor, before {@link #spec} is set, so the constructor hands the spec over through here first.
     */
    private static final ThreadLocal<WrightPieceSpec> BUILDING = new ThreadLocal<>();

    private static final WrightPieceSpec EMPTY = new WrightPieceSpec(
        "empty",
        new int[][] { { 0, 0, 0 } },
        new double[][][] { {} },
        new double[][][] { {} },
        new double[0][],
        0,
        false,
        false,
        false,
        0,
        null,
        false,
        false,
        new double[0][]
    );

    /**
     * This piece's own state properties; null when the piece does not have that state. Set by
     * {@link #createBlockStateDefinition} inside the Block constructor, so they must stay non-final with no
     * initialiser, which would run afterwards and wipe them.
     */
    private IntegerProperty partXProperty;

    private IntegerProperty partYProperty;

    private IntegerProperty partZProperty;

    private BooleanProperty mirroredProperty;

    /**
     * For a shelf whose default groups are baked into its model: true while nothing has been put on it, so the model
     * shows them; false once something has, and the renderer then draws each empty spot's group.
     */
    public static final BooleanProperty DECORATED = BooleanProperty.create("decorated");

    /** The shelves whose default groups are baked into the model (see {@link #DECORATED}). */
    public static final java.util.Set<String> BAKED_PROPS = java.util.Set.of("potion_shelf");

    private BooleanProperty decoratedProperty;

    /**
     * Only for the block codec, which {@link HorizontalDirectionalBlock} requires but this mod never serialises.
     */
    public static final MapCodec<WrightPieceBlock> CODEC = simpleCodec(properties -> new WrightPieceBlock(properties, null));

    private final WrightPieceSpec spec;

    /** [facing 2D index][mirrored 0/1][part] */
    private final VoxelShape[][][] outlines;

    private final VoxelShape[][][] collisions;

    public WrightPieceBlock(Properties properties, @Nullable WrightPieceSpec spec) {
        super(building(properties, spec));
        BUILDING.remove();
        this.spec = spec == null ? EMPTY : spec;
        var parts = this.spec.parts().length;
        this.outlines = new VoxelShape[4][2][parts];
        this.collisions = new VoxelShape[4][2][parts];

        for (var facing : Direction.Plane.HORIZONTAL) {
            for (int mirrored = 0; mirrored < 2; mirrored++) {
                for (int part = 0; part < parts; part++) {
                    outlines[facing.get2DDataValue()][mirrored][part] = shape(this.spec.outline()[part], facing, mirrored == 1);
                    collisions[facing.get2DDataValue()][mirrored][part] = shape(this.spec.collision()[part], facing, mirrored == 1);
                }
            }
        }

        var state = withPart(stateDefinition.any().setValue(FACING, Direction.NORTH), 0, 0, 0);

        // A boolean's first value is true: set the default explicitly, or a mirrorable piece would start flipped.
        if (mirroredProperty != null) {
            state = state.setValue(mirroredProperty, false);
        }

        if (decoratedProperty != null) {
            state = state.setValue(decoratedProperty, true);
        }

        registerDefaultState(state);
    }

    /** Hands {@code spec} to the state definition, which is built before the constructor body runs. */
    private static Properties building(Properties properties, @Nullable WrightPieceSpec spec) {
        BUILDING.set(spec == null ? EMPTY : spec);
        return properties;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // The part and mirror states
    // ---------------------------------------------------------------------------------------------------------------

    /** How many blocks the parts span along axis 0 (x), 1 (y) or 2 (z): one more than the largest part coordinate. */
    private static int span(WrightPieceSpec spec, int axis) {
        var max = 0;

        for (var part : spec.parts()) {
            max = Math.max(max, part[axis]);
        }

        return max + 1;
    }

    /** part_x of {@code state}; 0 when it is not a Wright piece or the piece is one block wide. */
    public static int partX(BlockState state) {
        return state.getBlock() instanceof WrightPieceBlock block && block.partXProperty != null
            ? state.getValue(block.partXProperty)
            : 0;
    }

    public static int partY(BlockState state) {
        return state.getBlock() instanceof WrightPieceBlock block && block.partYProperty != null
            ? state.getValue(block.partYProperty)
            : 0;
    }

    public static int partZ(BlockState state) {
        return state.getBlock() instanceof WrightPieceBlock block && block.partZProperty != null
            ? state.getValue(block.partZProperty)
            : 0;
    }

    /** Whether the piece in {@code state} is flipped left/right; false for pieces that cannot be flipped. */
    public static boolean mirrored(BlockState state) {
        return state.getBlock() instanceof WrightPieceBlock block && block.mirroredProperty != null
            && state.getValue(block.mirroredProperty);
    }

    /**
     * {@code state} as the part at {x, y, z}. A coordinate the piece has no state for is left alone (it can only be 0
     * there), and one outside the piece's span is clamped into it.
     */
    public static BlockState withPart(BlockState state, int x, int y, int z) {
        if (!(state.getBlock() instanceof WrightPieceBlock block)) {
            return state;
        }

        if (block.partXProperty != null) {
            state = state.setValue(block.partXProperty, clamp(block.partXProperty, x));
        }

        if (block.partYProperty != null) {
            state = state.setValue(block.partYProperty, clamp(block.partYProperty, y));
        }

        if (block.partZProperty != null) {
            state = state.setValue(block.partZProperty, clamp(block.partZProperty, z));
        }

        return state;
    }

    private static int clamp(IntegerProperty property, int value) {
        return Math.max(0, Math.min(property.getPossibleValues().size() - 1, value));
    }

    /**
     * The loot condition that picks this piece's origin part (0, 0, 0), or null when the piece is a single block and so
     * has no part states to test.
     */
    public net.minecraft.advancements.critereon.StatePropertiesPredicate.@Nullable Builder originProperties() {
        if (partXProperty == null && partYProperty == null && partZProperty == null) {
            return null;
        }

        var builder = net.minecraft.advancements.critereon.StatePropertiesPredicate.Builder.properties();

        if (partXProperty != null) {
            builder.hasProperty(partXProperty, 0);
        }

        if (partYProperty != null) {
            builder.hasProperty(partYProperty, 0);
        }

        if (partZProperty != null) {
            builder.hasProperty(partZProperty, 0);
        }

        return builder;
    }

    public WrightPieceSpec spec() {
        return spec;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Shapes
    // ---------------------------------------------------------------------------------------------------------------

    private static VoxelShape shape(double[][] boxes, Direction facing, boolean mirrored) {
        var shape = Shapes.empty();

        for (var box : boxes) {
            double x0 = box[0], y0 = box[1], z0 = box[2], x1 = box[3], y1 = box[4], z1 = box[5];

            if (mirrored) {
                var flipped = 16 - x1;
                x1 = 16 - x0;
                x0 = flipped;
            }

            shape = Shapes.or(shape, rotated(facing, x0, Math.max(0, y0), z0, x1, Math.min(16, y1), z1));
        }

        return shape.optimize();
    }

    /** Rotates the north-facing box about the block centre, the same way the blockstate rotates the model. */
    private static VoxelShape rotated(Direction facing, double x0, double y0, double z0, double x1, double y1, double z1) {
        x0 = Math.max(0, x0);
        z0 = Math.max(0, z0);
        x1 = Math.min(16, x1);
        z1 = Math.min(16, z1);

        if (x1 <= x0 || y1 <= y0 || z1 <= z0) {
            return Shapes.empty();
        }

        return switch (facing) {
            case EAST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
            case SOUTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
            case WEST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
            default -> Block.box(x0, y0, z0, x1, y1, z1);
        };
    }

    private int partIndex(BlockState state) {
        return Math.max(0, spec.partIndex(partX(state), partY(state), partZ(state)));
    }

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        var shape = outlines[state.getValue(FACING).get2DDataValue()][mirrored(state) ? 1 : 0][partIndex(state)];
        return shape.isEmpty() ? Shapes.block() : shape;
    }

    @Override
    protected @NotNull VoxelShape getCollisionShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return collisions[state.getValue(FACING).get2DDataValue()][mirrored(state) ? 1 : 0][partIndex(state)];
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        var building = BUILDING.get();

        if (building == null) {
            building = EMPTY;
        }

        builder.add(FACING);
        partXProperty = PART_X_BY_SIZE[Math.min(span(building, 0), 3)];
        partYProperty = PART_Y_BY_SIZE[Math.min(span(building, 1), 3)];
        partZProperty = PART_Z_BY_SIZE[Math.min(span(building, 2), 2)];
        mirroredProperty = building.mirror() ? MIRRORED : null;
        decoratedProperty = BAKED_PROPS.contains(building.id()) ? DECORATED : null;

        if (decoratedProperty != null) {
            builder.add(decoratedProperty);
        }

        if (partXProperty != null) {
            builder.add(partXProperty);
        }

        if (partYProperty != null) {
            builder.add(partYProperty);
        }

        if (partZProperty != null) {
            builder.add(partZProperty);
        }

        if (mirroredProperty != null) {
            builder.add(mirroredProperty);
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Parts
    // ---------------------------------------------------------------------------------------------------------------

    /** The direction "to the right" of the piece as you face its front - where part_x grows. */
    public static Direction rightOf(Direction facing) {
        return facing.getClockWise();
    }

    public static boolean isOrigin(BlockState state) {
        return partX(state) == 0 && partY(state) == 0 && partZ(state) == 0;
    }

    public static BlockPos originOf(BlockPos pos, BlockState state) {
        var facing = state.getValue(FACING);
        return pos.relative(rightOf(facing), -partX(state))
            .below(partY(state))
            .relative(facing.getOpposite(), -partZ(state));
    }

    /** Every part of the piece that {@code pos} (any of its parts) belongs to. */
    public java.util.List<BlockPos> partPositions(BlockPos pos, BlockState state) {
        var origin = originOf(pos, state);
        var facing = state.getValue(FACING);
        var positions = new java.util.ArrayList<BlockPos>();

        for (var part : spec.parts()) {
            positions.add(partPos(origin, facing, part));
        }

        return positions;
    }

    /**
     * Client smoke particles: the incense burner and smoke bowl from the origin part, and every flame on a piece, sized
     * to the flame (PieceSmoke).
     */
    @Override
    public void animateTick(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull net.minecraft.util.RandomSource random
    ) {
        super.animateTick(state, level, pos, random);

        if (isOrigin(state)) {
            PieceUses.smoke(spec.id(), level, pos, random);
            PieceSmoke.flames(spec.id(), level, pos, state.getValue(FACING), mirrored(state), random);
        }
    }

    private static BlockPos partPos(BlockPos origin, Direction facing, int[] part) {
        return origin.relative(rightOf(facing), part[0]).above(part[1]).relative(facing.getOpposite(), part[2]);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing;

        if (spec.wall() && context.getClickedFace().getAxis().isHorizontal()) {
            // Clicked the side of a block: the piece's back goes against it, so it faces the way the face points.
            facing = context.getClickedFace();
        } else {
            facing = context.getHorizontalDirection().getOpposite();
        }

        var origin = context.getClickedPos();
        var level = context.getLevel();
        var player = context.getPlayer();
        // The same test vanilla's BlockItem runs on the clicked block, run here on every other part, so a 2-tall or
        // 2-wide piece can never be placed into a player or mob standing where its extra parts go.
        var collision = player == null ? CollisionContext.empty() : CollisionContext.of(player);

        if (spec.hanging() && !Block.canSupportCenter(level, origin.above(), Direction.DOWN)) {
            return null;
        }

        for (var part : spec.parts()) {
            if (part[0] == 0 && part[1] == 0 && part[2] == 0) {
                continue;
            }

            var pos = partPos(origin, facing, part);
            var partState = withPart(defaultBlockState().setValue(FACING, facing), part[0], part[1], part[2]);

            if (
                level.isOutsideBuildHeight(pos)
                    || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.getBlockState(pos).canBeReplaced(context)
                    || !level.isUnobstructed(partState, pos, collision)
            ) {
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

        if (level.isClientSide) {
            return;
        }

        var facing = state.getValue(FACING);

        for (var part : spec.parts()) {
            if (part[0] != 0 || part[1] != 0 || part[2] != 0) {
                level.setBlock(
                    partPos(pos, facing, part),
                    withPart(state, part[0], part[1], part[2]),
                    Block.UPDATE_ALL
                );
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
        // A non-origin part broken by hand: drop the origin's loot here (not in creative); the origin then goes
        // silently.
        if (!level.isClientSide && !isOrigin(state)) {
            var origin = originOf(pos, state);
            var originState = level.getBlockState(origin);

            if (originState.is(this)) {
                // Only with a tool that may harvest it, as breaking the origin itself requires.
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
        // Not on a move (a Sable ship carries every part, data included; pistons cannot push pieces): dropping or
        // clearing parts here would duplicate the piece and what it holds.
        if (!state.is(newState.getBlock()) && !movedByPiston) {
            if (isOrigin(state) && level.getBlockEntity(pos) instanceof WrightStorageBlockEntity storage) {
                // What was stored comes out with it.
                Containers.dropContents(level, pos, storage);
            }

            if (isOrigin(state) && level.getBlockEntity(pos) instanceof WrightShelfBlockEntity shelf) {
                // What players put on a shelf comes off with it (never the default groups - they are only drawn).
                shelf.dropAll(level, pos);
            }

            // Whichever part went first, the rest go with it, silently (the piece drops once, from its origin).
            var origin = originOf(pos, state);
            var facing = state.getValue(FACING);

            // A part other than the origin removed by anything but a player's hand (an explosion, hive carving, a
            // command, another mod): the piece drops from its origin here. Otherwise the origin went silently and the
            // piece was lost (the hand path drops it in playerWillDestroy and clears the origin first).
            if (!isOrigin(state) && level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                var originState = level.getBlockState(origin);

                if (originState.is(this)) {
                    Block.dropResources(originState, serverLevel, origin, level.getBlockEntity(origin));
                }
            }

            for (var part : spec.parts()) {
                var other = partPos(origin, facing, part);

                if (!other.equals(pos) && level.getBlockState(other).is(this)) {
                    level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                }
            }
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean canSurvive(@NotNull BlockState state, @NotNull LevelReader level, @NotNull BlockPos pos) {
        return !spec.hanging() || Block.canSupportCenter(level, pos.above(), Direction.DOWN);
    }

    @Override
    protected @NotNull BlockState updateShape(
        @NotNull BlockState state,
        @NotNull Direction direction,
        @NotNull BlockState neighbor,
        @NotNull LevelAccessor level,
        @NotNull BlockPos pos,
        @NotNull BlockPos neighborPos
    ) {
        // A hanging piece whose ceiling is gone falls (vanilla then drops it, as it does a lantern).
        if (spec.hanging() && direction == Direction.UP && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }

        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Using it: sit, open, or flip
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
        var bottle = stack.is(Items.GLASS_BOTTLE);

        if (!spec.fills() || (!bottle && !stack.is(Items.BUCKET))) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (!level.isClientSide) {
            var water = bottle ? PotionContents.createItemStack(Items.POTION, Potions.WATER) : new ItemStack(Items.WATER_BUCKET);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, water));
            level.playSound(null, pos, bottle ? SoundEvents.BOTTLE_FILL : SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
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
        var origin = originOf(pos, state);

        // Instruments play; the perch and cage take a shoulder parrot.
        var use = PieceUses.use(spec.id(), level.getBlockState(origin), level, origin, player);

        if (use != null) {
            return use;
        }

        // The Butcher Block, Spirit Totem and Tracker Table are job sites with their own screens.
        var station = com.predator.common.gameplay.workstation.Workstations.menu(spec.id(), level, origin);

        if (station != null) {
            if (!level.isClientSide) {
                player.openMenu(station);
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (spec.storage() > 0) {
            // A piece put down by a command or structure has no parts and possibly no storage; then nothing opens.
            if (!(level.getBlockEntity(origin) instanceof WrightStorageBlockEntity storage)) {
                return InteractionResult.PASS;
            }

            if (!level.isClientSide) {
                player.openMenu(storage);
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (spec.seats().length > 0) {
            return sit(state, level, origin, player, hit.getLocation());
        }

        if (spec.mirror() && player.getMainHandItem().isEmpty()) {
            if (!level.isClientSide) {
                flip(state, level, origin);
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    /** Sits the player on the free seat nearest the click. Sneaking, or already riding, does nothing. */
    private InteractionResult sit(BlockState state, Level level, BlockPos origin, Player player, Vec3 click) {
        if (player.isShiftKeyDown() || player.isPassenger()) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        var facing = state.getValue(FACING);
        var mirrored = mirrored(state);
        Vec3 best = null;

        for (var seat : spec.seats()) {
            var point = seatPoint(origin, facing, mirrored, seat);

            if (!WrightSeatEntity.occupied(level, point) && (best == null || point.distanceToSqr(click) < best.distanceToSqr(click))) {
                best = point;
            }
        }

        if (best == null) {
            return InteractionResult.PASS;
        }

        var entity = WrightSeatEntity.create(level, origin, best, facing);
        level.addFreshEntity(entity);
        player.startRiding(entity);
        return InteractionResult.CONSUME;
    }

    /**
     * The inverse of {@link #seatPoint}: a world position (a click) in piece pixels, as the model was authored (facing
     * north, origin block at 0..16).
     */
    public static Vec3 toPiece(BlockPos origin, Direction facing, boolean mirrored, Vec3 world) {
        // Block-local, centred on the origin block.
        var wx = world.x - origin.getX() - 0.5;
        var wy = world.y - origin.getY();
        var wz = world.z - origin.getZ() - 0.5;
        double x, z;

        switch (facing) {
            case EAST -> {
                x = wz;
                z = -wx;
            }
            case SOUTH -> {
                x = -wx;
                z = -wz;
            }
            case WEST -> {
                x = -wz;
                z = wx;
            }
            default -> {
                x = wx;
                z = wz;
            }
        }

        if (mirrored) {
            x = -x;
        }

        return new Vec3((x + 0.5) * 16.0, wy * 16.0, (z + 0.5) * 16.0);
    }

    /** A seat point in piece pixels, turned with the piece, as a world position. */
    private static Vec3 seatPoint(BlockPos origin, Direction facing, boolean mirrored, double[] seat) {
        // Centred on the origin block, x flipped first when mirrored, then rotated like the model.
        var x = seat[0] / 16.0 - 0.5;
        var z = seat[2] / 16.0 - 0.5;

        if (mirrored) {
            x = -x;
        }

        double wx, wz;

        switch (facing) {
            case EAST -> {
                wx = -z;
                wz = x;
            }
            case SOUTH -> {
                wx = -x;
                wz = -z;
            }
            case WEST -> {
                wx = z;
                wz = -x;
            }
            default -> {
                wx = x;
                wz = z;
            }
        }

        return new Vec3(origin.getX() + 0.5 + wx, origin.getY() + seat[1] / 16.0, origin.getZ() + 0.5 + wz);
    }

    /** Flips the whole piece left/right, every part together. */
    private void flip(BlockState state, Level level, BlockPos origin) {
        var facing = state.getValue(FACING);
        if (mirroredProperty == null) {
            return;
        }

        var mirrored = !mirrored(state);

        for (var part : spec.parts()) {
            var pos = partPos(origin, facing, part);
            var partState = level.getBlockState(pos);

            if (partState.is(this)) {
                level.setBlock(pos, partState.setValue(mirroredProperty, mirrored), Block.UPDATE_ALL);
            }
        }

        level.playSound(null, origin, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
