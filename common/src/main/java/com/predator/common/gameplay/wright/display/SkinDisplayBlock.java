package com.predator.common.gameplay.wright.display;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A skin stretched on a lashed log frame, hung on a wall (1x1, 1x2 tall, 2x1 wide or 2x2, by the mob). No items go on
 * it; the frame is a baked model and the skin is drawn by {@code DisplayRenderer} from the mob's own texture. Bigger
 * frames are multi-part like the other display pieces: they grow to the right and up from the clicked spot.
 */
public class SkinDisplayBlock extends DisplayBlock {

    /** A 2px plate against the wall, per facing (the frame sits at the back of the block). */
    private static final Map<Direction, VoxelShape> PLATES = new EnumMap<>(
        Map.of(
            Direction.NORTH,
            Block.box(0, 0, 14, 16, 16, 16),
            Direction.SOUTH,
            Block.box(0, 0, 0, 16, 16, 2),
            Direction.WEST,
            Block.box(14, 0, 0, 16, 16, 16),
            Direction.EAST,
            Block.box(0, 0, 0, 2, 16, 16)
        )
    );

    private final Skin skin;

    public SkinDisplayBlock(Skin skin, Properties properties) {
        super(new DisplayLayout(skin.width(), skin.height(), List.of(), null, List.of()), Shapes.block(), properties);
        this.skin = skin;
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(properties -> new SkinDisplayBlock(skin, properties));
    }

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return PLATES.get(state.getValue(FACING));
    }

    public Skin skin() {
        return skin;
    }

    /**
     * Hung on the face that was clicked: it faces away from that wall. On a floor or ceiling, it faces the player.
     * <p>
     * Nov 8 - the parent now checks the room for every part with THIS facing (it used to check the player's facing
     * first and then re-check, so a clear wall could be refused, and the re-check skipped the world border and build
     * height).
     */
    @Override
    protected Direction placementFacing(BlockPlaceContext context) {
        return context.getClickedFace().getAxis().isHorizontal() ? context.getClickedFace() : super.placementFacing(context);
    }
}
