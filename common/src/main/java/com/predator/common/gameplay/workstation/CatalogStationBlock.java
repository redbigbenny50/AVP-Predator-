package com.predator.common.gameplay.workstation;

import com.predator.common.gameplay.wright.WrightDecorBlock;
import com.predator.common.gameplay.wright.WrightTableBlockEntity;
import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
 * Nov 8 - a workstation that is also a catalog table (the Armorer Table): the same block model and shape as before, now
 * holding the Wright Table's store, outputs and craft queue ({@link WrightTableBlockEntity}, whose catalog follows this
 * block). Still the job site that gives a worshipper its profession.
 * <p>
 * Breaking it drops everything in its store and outputs, like the Wright Table.
 */
public class CatalogStationBlock extends WrightDecorBlock implements EntityBlock {

    public CatalogStationBlock(Properties properties, double height) {
        super(properties, false, 0, 0, 0, 16, height, 16);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new WrightTableBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
        @NotNull Level level,
        @NotNull BlockState state,
        @NotNull BlockEntityType<T> type
    ) {
        return level.isClientSide || type != PredatorBlockEntityTypes.WRIGHT_TABLE.get()
            ? null
            : (BlockEntityTicker<T>) (BlockEntityTicker<WrightTableBlockEntity>) WrightTableBlockEntity::serverTick;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hit
    ) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (level.getBlockEntity(pos) instanceof WrightTableBlockEntity table) {
            player.openMenu(table);
        }

        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState newState,
        boolean movedByPiston
    ) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WrightTableBlockEntity table) {
            Containers.dropContents(level, pos, table);
            level.updateNeighbourForOutputSignal(pos, this);
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
