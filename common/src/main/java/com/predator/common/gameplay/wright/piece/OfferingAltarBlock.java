package com.predator.common.gameplay.wright.piece;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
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
 * Nov 29 - the Offering Altar. [stated] It "takes the skull and then displays it and consumes it next day which would
 * stop displaying it". Right-click with a cleaned skull: it sits on top of the altar and the clan rep is given at once;
 * at the next day it is consumed. One skull at a time. The skull belongs to the clan once offered, so breaking the
 * altar does not give it back (otherwise an offering could be made again and again for rep).
 */
public class OfferingAltarBlock extends WrightPieceBlock implements EntityBlock {

    public OfferingAltarBlock(Properties properties, @Nullable WrightPieceSpec spec) {
        super(properties, spec);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return isOrigin(state) ? new OfferingAltarBlockEntity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
        @NotNull Level level,
        @NotNull BlockState state,
        @NotNull BlockEntityType<T> type
    ) {
        // Server only; the tick returns at once while the altar is empty, and checks the day every 5 seconds.
        return level.isClientSide || type != PredatorBlockEntityTypes.OFFERING_ALTAR.get()
            ? null
            : (BlockEntityTicker<T>) (BlockEntityTicker<OfferingAltarBlockEntity>) OfferingAltarBlockEntity::serverTick;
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
        if (!com.predator.common.gameplay.clan.ClanRepEvents.isCleanedSkull(stack)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }

        if (
            level instanceof net.minecraft.server.level.ServerLevel serverLevel
                && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                && level.getBlockEntity(originOf(pos, state)) instanceof OfferingAltarBlockEntity altar
        ) {
            com.predator.common.gameplay.clan.ClanRepEvents.offer(serverLevel, altar, serverPlayer, stack);
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
