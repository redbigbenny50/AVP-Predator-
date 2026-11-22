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
 * One of the sixteen dye liquids. It flows like water (same reach, drop-off and speed) but NEVER makes new sources: two
 * sources side by side do not fill the gap, so every block of dye liquid came from a full dye bucket or a crucible.
 * <p>
 * Nov 7 - [stated] it counts as water ("except for infinite water pools"): all 32 dye fluids are in the vanilla
 * {@code minecraft:water} fluid tag, so entities swim and drown in it on both loaders, it puts out fire, hardens
 * concrete powder, makes stone/obsidian against lava and sponges soak it up. Being in the tag does NOT make sources:
 * that is decided only by {@link #canConvertToSource} (verified in the bytecode - vanilla's FlowingFluid and NeoForge's
 * per-state hook both end at this method, and NeoForge's FluidType flag defaults to false).
 * <p>
 * NeoForge needs a FluidType on every fluid; the NeoForge subclasses add it (see {@link DyeFluidFactory}), the same
 * pattern avp_human uses for latex.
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
        // Exactly as water: only something flowing DOWN into it, and never another water-tagged fluid. Nov 8 - this
        // used
        // to be "not itself", which let water or another dye colour falling onto a pool overwrite it, and two colours
        // stacked in a column could keep overwriting each other. Now dye, water and other dyes stay put like water
        // does; lava falling in is still handled by lava itself (stone/obsidian), because dye counts as water.
        return direction == Direction.DOWN && !fluid.is(net.minecraft.tags.FluidTags.WATER);
    }

    @Override
    public int getTickDelay(@NotNull LevelReader level) {
        return TICK_DELAY;
    }

    /** ⚠ The whole point: no infinite sources. */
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
