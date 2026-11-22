package com.predator.common.gameplay.wright.piece;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Nov 8 - a hearth you can cook on, like a campfire: the clay hearth (four on its spit) and the hearth mantel (two on
 * its grate). Right-click with anything that has a campfire recipe to put it on; it cooks in the recipe's time and pops
 * out in front. Smoke rises while something cooks. Breaking the hearth drops what was on it.
 */
public class HearthPieceBlock extends WrightPieceBlock implements EntityBlock {

    private final int slots;

    public HearthPieceBlock(Properties properties, @Nullable WrightPieceSpec spec, int slots) {
        super(properties, spec);
        this.slots = slots;
    }

    public int slots() {
        return slots;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return isOrigin(state) ? new HearthBlockEntity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
        @NotNull Level level,
        @NotNull BlockState state,
        @NotNull BlockEntityType<T> type
    ) {
        // Server only; the tick itself returns at once when nothing is on the hearth.
        return level.isClientSide || type != PredatorBlockEntityTypes.HEARTH.get()
            ? null
            : (BlockEntityTicker<T>) (BlockEntityTicker<HearthBlockEntity>) HearthBlockEntity::serverTick;
    }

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
        var origin = originOf(pos, state);

        if (level.getBlockEntity(origin) instanceof HearthBlockEntity hearth) {
            var recipe = hearth.recipeFor(stack);

            if (recipe.isPresent()) {
                if (!level.isClientSide && hearth.place(player, stack, recipe.get().value().getCookingTime())) {
                    player.awardStat(Stats.INTERACT_WITH_CAMPFIRE);
                    return ItemInteractionResult.SUCCESS;
                }

                return ItemInteractionResult.CONSUME;
            }
        }

        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected void onRemove(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState newState,
        boolean movedByPiston
    ) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof HearthBlockEntity hearth) {
            hearth.dropAll(level, pos);
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void animateTick(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        super.animateTick(state, level, pos, random);

        // Smoke curls up from the food while something cooks.
        if (level.getBlockEntity(pos) instanceof HearthBlockEntity hearth && hearth.isCooking() && random.nextFloat() < 0.3F) {
            level.addParticle(
                ParticleTypes.SMOKE,
                pos.getX() + 0.3D + random.nextDouble() * 0.4D,
                pos.getY() + 1.05D,
                pos.getZ() + 0.3D + random.nextDouble() * 0.4D,
                0.0D,
                0.03D,
                0.0D
            );
        }
    }
}
