package com.predator.common.gameplay.workstation.feast;

import com.mojang.serialization.MapCodec;
import com.predator.common.registry.init.PredatorDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 8 - the Hunter's Feast: a platter the Butcher cooks from up to three different meats. Place it and anyone can eat
 * from it: each serving gives every buff of its meats for 5 minutes (and a little food, like cake). 8 servings, then
 * the platter is gone.
 * <p>
 * The meats are blockstate booleans rather than a block entity: six booleans, eight servings and four facings is a
 * fixed, cheap state set, and nothing ticks.
 */
public class FeastPlatterBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<FeastPlatterBlock> CODEC = simpleCodec(FeastPlatterBlock::new);

    public static final int SERVINGS = 8;

    public static final IntegerProperty SERVINGS_LEFT = IntegerProperty.create("servings", 1, SERVINGS);

    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 5, 15);

    public FeastPlatterBlock(Properties properties) {
        super(properties);
        var state = stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SERVINGS_LEFT, SERVINGS);

        for (var meat : FeastMeat.values()) {
            state = state.setValue(meat.property(), false);
        }

        registerDefaultState(state);
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SERVINGS_LEFT);

        for (var meat : FeastMeat.values()) {
            builder.add(meat.property());
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        var meats = context.getItemInHand().get(PredatorDataComponents.FEAST_MEATS.get());

        if (meats != null) {
            for (var item : meats) {
                var meat = FeastMeat.of(item);

                if (meat != null) {
                    state = state.setValue(meat.property(), true);
                }
            }
        }

        return state;
    }

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(@NotNull BlockState state, @NotNull LevelReader level, @NotNull BlockPos pos) {
        return level.getBlockState(pos.below()).isSolid();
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
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
            ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
            : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hit
    ) {
        if (!(level instanceof ServerLevel)) {
            return InteractionResult.SUCCESS;
        }

        for (var meat : FeastMeat.values()) {
            if (state.getValue(meat.property())) {
                player.addEffect(new MobEffectInstance(meat.effect(), FeastMeat.DURATION, 0));
            }
        }

        // A little food, like a slice of cake.
        player.getFoodData().eat(4, 0.4F);
        level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0F, 1.0F);
        level.gameEvent(player, GameEvent.EAT, pos);
        var left = state.getValue(SERVINGS_LEFT);

        if (left <= 1) {
            level.removeBlock(pos, false);
            level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
        } else {
            level.setBlock(pos, state.setValue(SERVINGS_LEFT, left - 1), Block.UPDATE_ALL);
        }

        return InteractionResult.CONSUME;
    }
}
