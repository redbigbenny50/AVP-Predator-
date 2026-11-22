package com.predator.common.gameplay.workstation;

import com.predator.common.gameplay.wright.WrightDecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 8 - a workstation with a work-at-once screen and no storage (the Metalsmith Table): right-click opens it. Like an
 * anvil, anything left in its slots goes back to the player when the screen closes, so the block needs no block entity.
 */
public class MenuStationBlock extends WrightDecorBlock {

    /** Builds the station's menu for a player at this block. */
    public interface Factory {

        net.minecraft.world.inventory.AbstractContainerMenu create(
            int containerId,
            net.minecraft.world.entity.player.Inventory inventory,
            ContainerLevelAccess access
        );
    }

    private final Factory factory;

    public MenuStationBlock(Properties properties, double height, Factory factory) {
        super(properties, false, 0, 0, 0, 16, height, 16);
        this.factory = factory;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hit
    ) {
        if (!level.isClientSide) {
            player.openMenu(provider(state, level, pos));
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected MenuProvider getMenuProvider(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos) {
        return provider(state, level, pos);
    }

    private MenuProvider provider(BlockState state, Level level, BlockPos pos) {
        return new SimpleMenuProvider(
            (id, inventory, player) -> factory.create(id, inventory, ContainerLevelAccess.create(level, pos)),
            Component.translatable(state.getBlock().getDescriptionId())
        );
    }
}
