package com.predator.common.gameplay.dye;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.jetbrains.annotations.NotNull;

/**
 * The placed dye liquid. Recolours dyeable blocks only on change: when the liquid arrives it recolours its six
 * neighbours, and when a neighbour changes that one block is checked. A still pool costs nothing.
 */
public class DyeLiquidBlock extends LiquidBlock {

    private final DyeColor color;

    public DyeLiquidBlock(DyeColor color, FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
        this.color = color;
    }

    public DyeColor color() {
        return color;
    }

    @Override
    protected void onPlace(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState oldState,
        boolean movedByPiston
    ) {
        super.onPlace(state, level, pos, oldState, movedByPiston);

        // Only on arrival: a level change within the same liquid is not new contact.
        if (!level.isClientSide && !oldState.is(this)) {
            Dyeables.recolorAround(level, pos, color);
        }
    }

    @Override
    protected void neighborChanged(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Block neighborBlock,
        @NotNull BlockPos neighborPos,
        boolean movedByPiston
    ) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);

        if (!level.isClientSide) {
            // recolor() is a no-op for a block already this colour, so one liquid cannot loop; recolorFromLiquid
            // refuses a block touched by two colours, which would ping-pong forever.
            Dyeables.recolorFromLiquid(level, neighborPos, color);
        }
    }
}
