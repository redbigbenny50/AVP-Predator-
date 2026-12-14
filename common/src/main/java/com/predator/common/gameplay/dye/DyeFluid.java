package com.predator.common.gameplay.dye;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.NotNull;

/**
 * One of the sixteen dye liquids. Flows like water but never makes new sources, so every block of it came from a full
 * dye bucket or a crucible. All 32 dye fluids are in {@code minecraft:water}, so they act as water (swimming, drowning,
 * fire, concrete, lava) - but sources are decided only by {@link #canConvertToSource}. NeoForge subclasses add the
 * FluidType (see {@link DyeFluidFactory}).
 */
public abstract class DyeFluid extends FlowingFluid {

    public static final int SLOPE_FIND_DISTANCE = 4;

    public static final int DROP_OFF = 1;

    public static final int TICK_DELAY = 5;

    private static final float EXPLOSION_RESISTANCE = 100.0F;

    protected final DyeColor color;

    protected DyeFluid(DyeColor color) {
        this.color = color;
    }

    public DyeColor color() {
        return color;
    }

    @Override
    public @NotNull Fluid getFlowing() {
        return DyeFluids.flowing(color).get();
    }

    @Override
    public @NotNull Fluid getSource() {
        return DyeFluids.source(color).get();
    }

    /** A bucket scooping a source gets back a FULL dye bucket. */
    @Override
    public @NotNull Item getBucket() {
        return DyeItems.bucket(color).get();
    }

    @Override
    protected void beforeDestroyingBlock(@NotNull LevelAccessor level, @NotNull BlockPos pos, @NotNull BlockState state) {
        var blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        net.minecraft.world.level.block.Block.dropResources(state, level, pos, blockEntity);
    }

    @Override
    public int getSlopeFindDistance(@NotNull LevelReader level) {
        return SLOPE_FIND_DISTANCE;
    }

    @Override
    public int getDropOff(@NotNull LevelReader level) {
        return DROP_OFF;
    }

    @Override
    public @NotNull BlockState createLegacyBlock(@NotNull FluidState state) {
        return DyeBlocks.liquid(color).get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    @Override
    public boolean isSame(@NotNull Fluid fluid) {
        return fluid == DyeFluids.source(color).get() || fluid == DyeFluids.flowing(color).get();
    }

    @Override
    public boolean canBeReplacedWith(
        @NotNull FluidState fluidState,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull Fluid fluid,
        @NotNull Direction direction
    ) {
        // As water: only something flowing down into it, and never another water-tagged fluid, so dyes and water
        // falling onto a pool do not overwrite it. Dye is not renewable, so a source only gives way to lava, which
        // turns it to stone as it does water. Lava falling in is handled by lava itself.
        return direction == Direction.DOWN
            && !fluid.is(net.minecraft.tags.FluidTags.WATER)
            && (!fluidState.isSource() || fluid.is(net.minecraft.tags.FluidTags.LAVA));
    }

    @Override
    public int getTickDelay(@NotNull LevelReader level) {
        return TICK_DELAY;
    }

    /** No infinite sources. */
    @Override
    protected boolean canConvertToSource(@NotNull Level level) {
        return false;
    }

    @Override
    protected float getExplosionResistance() {
        return EXPLOSION_RESISTANCE;
    }

    public static class Flowing extends DyeFluid {

        public Flowing(DyeColor color) {
            super(color);
        }

        @Override
        protected void createFluidStateDefinition(StateDefinition.@NotNull Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(@NotNull FluidState state) {
            return state.getValue(LEVEL);
        }

        @Override
        public boolean isSource(@NotNull FluidState state) {
            return false;
        }
    }

    public static class Source extends DyeFluid {

        public Source(DyeColor color) {
            super(color);
        }

        @Override
        public int getAmount(@NotNull FluidState state) {
            return 8;
        }

        @Override
        public boolean isSource(@NotNull FluidState state) {
            return true;
        }
    }
}
