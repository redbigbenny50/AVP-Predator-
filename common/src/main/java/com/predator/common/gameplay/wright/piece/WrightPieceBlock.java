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
 * A stone or ornate Wright Table piece (Temple, Homes, Village and Ornate sets). One class covers all of them; what a
 * piece does comes from its {@link WrightPieceSpec}:
 * <ul>
 * <li>Size: a piece can fill up to 3 x 3 x 2 blocks. Extra parts grow to the right (as you face its front), up and
 * back. Every part draws its own block's slice of the model, so lighting and culling stay correct. Breaking any part
 * breaks the whole piece, which drops once, from its origin.</li>
 * <li>Walk-through: doorways (the archway, the glyph doorframe, the bead curtain) leave their opening out of the
 * collision box, so you walk through them. The archway's opening is never filled at all.</li>
 * <li>Seats, storage, beds, light, and the mirror flip, as the spec says.</li>
 * <li>Hanging pieces (the Clay Lantern) need a block above them, and drop when it goes, like a vanilla lantern.</li>
 * <li>Water pieces (the Water Jar, Well, Fountain and Water Trough) fill glass bottles and buckets, and never run
 * dry.</li>
 * </ul>
 */
public class WrightPieceBlock extends HorizontalDirectionalBlock {

    public static final IntegerProperty PART_X = IntegerProperty.create("part_x", 0, 2);

    public static final IntegerProperty PART_Y = IntegerProperty.create("part_y", 0, 2);

    public static final IntegerProperty PART_Z = IntegerProperty.create("part_z", 0, 1);

    public static final BooleanProperty MIRRORED = BooleanProperty.create("mirrored");

    /**
     * ⚠ Only used by the block codec, which this mod never serialises; a piece is always built through its constructor
     * with a real spec. The codec exists because {@link HorizontalDirectionalBlock} requires one.
     */
    public static final MapCodec<WrightPieceBlock> CODEC = simpleCodec(properties -> new WrightPieceBlock(properties, null));

    private final WrightPieceSpec spec;

    /** [facing 2D index][mirrored 0/1][part] */
    private final VoxelShape[][][] outlines;

    private final VoxelShape[][][] collisions;

    public WrightPieceBlock(Properties properties, @Nullable WrightPieceSpec spec) {
        super(properties);
        this.spec = spec == null
            ? new WrightPieceSpec(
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
            )
            : spec;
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

        registerDefaultState(
            stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART_X, 0)
                .setValue(PART_Y, 0)
                .setValue(PART_Z, 0)
                .setValue(MIRRORED, false)
        );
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
        return Math.max(0, spec.partIndex(state.getValue(PART_X), state.getValue(PART_Y), state.getValue(PART_Z)));
    }

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        var shape = outlines[state.getValue(FACING).get2DDataValue()][state.getValue(MIRRORED) ? 1 : 0][partIndex(state)];
        return shape.isEmpty() ? Shapes.block() : shape;
    }

    @Override
    protected @NotNull VoxelShape getCollisionShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return collisions[state.getValue(FACING).get2DDataValue()][state.getValue(MIRRORED) ? 1 : 0][partIndex(state)];
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART_X, PART_Y, PART_Z, MIRRORED);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Parts
    // ---------------------------------------------------------------------------------------------------------------

    /** The direction "to the right" of the piece as you face its front - where part_x grows. */
    public static Direction rightOf(Direction facing) {
        return facing.getClockWise();
    }

    public static boolean isOrigin(BlockState state) {
        return state.getValue(PART_X) == 0 && state.getValue(PART_Y) == 0 && state.getValue(PART_Z) == 0;
    }

    public static BlockPos originOf(BlockPos pos, BlockState state) {
        var facing = state.getValue(FACING);
        return pos.relative(rightOf(facing), -state.getValue(PART_X))
            .below(state.getValue(PART_Y))
            .relative(facing.getOpposite(), -state.getValue(PART_Z));
    }

    /** Nov 8 - every part of the piece that {@code pos} (any of its parts) belongs to. */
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
     * Nov 8 - the incense burner and smoke bowl smoke (client particles, from the piece's origin part). Nov 21 - and
     * every flame on a piece smokes, sized to the flame (PieceSmoke).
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
            PieceSmoke.flames(spec.id(), level, pos, state.getValue(FACING), state.getValue(MIRRORED), random);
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
            var partState = defaultBlockState().setValue(FACING, facing)
                .setValue(PART_X, part[0])
                .setValue(PART_Y, part[1])
                .setValue(PART_Z, part[2]);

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
                    state.setValue(PART_X, part[0]).setValue(PART_Y, part[1]).setValue(PART_Z, part[2]),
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
        // A non-origin part broken by hand: the ORIGIN's drop is what the player should get, so drop it here (not in
        // creative), then the origin goes without dropping again.
        if (!level.isClientSide && !isOrigin(state)) {
            var origin = originOf(pos, state);
            var originState = level.getBlockState(origin);

            if (originState.is(this)) {
                if (!player.isCreative()) {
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
        if (!state.is(newState.getBlock())) {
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

        // Nov 8 - instruments play, the perch and cage take a shoulder parrot.
        var use = PieceUses.use(spec.id(), level.getBlockState(origin), level, origin, player);

        if (use != null) {
            return use;
        }

        // Nov 8 - the Butcher Block, Spirit Totem and Tracker Table are job sites with their own screens.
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
        var mirrored = state.getValue(MIRRORED);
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
        var mirrored = !state.getValue(MIRRORED);

        for (var part : spec.parts()) {
            var pos = partPos(origin, facing, part);
            var partState = level.getBlockState(pos);

            if (partState.is(this)) {
                level.setBlock(pos, partState.setValue(MIRRORED, mirrored), Block.UPDATE_ALL);
            }
        }

        level.playSound(null, origin, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
