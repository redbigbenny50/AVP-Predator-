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
 * The placed dye liquid. Recolours dyeable blocks it touches - but only when something CHANGES: when the liquid first
 * arrives in a block (spreading or poured) it recolours its six neighbours, and when a neighbour changes (a block
 * placed against the liquid) that one block is checked. A pool that just sits there costs nothing.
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

        // Only on ARRIVAL: a level change within the same liquid is not new contact.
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
            // ⚠ recolor() is a no-op for anything not dyeable or already this colour, so one liquid cannot loop: the
            // recolour itself notifies us once, finds the block already our colour, and stops. Two DIFFERENT colours
            // touching one block could ping-pong it forever - recolorFromLiquid refuses that case.
            Dyeables.recolorFromLiquid(level, neighborPos, color);
        }
    }
}
