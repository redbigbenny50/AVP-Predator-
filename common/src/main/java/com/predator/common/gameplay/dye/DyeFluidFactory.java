package com.predator.common.gameplay.dye;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.material.Fluid;

import java.util.function.Function;

/**
 * Builds the dye fluids. Common code uses plain {@link DyeFluid}s; NeoForge installs a factory that returns its own
 * subclasses carrying a FluidType, and must do so BEFORE the registries flush.
 */
public final class DyeFluidFactory {

    private static Factory factory = new Factory() {};

    private DyeFluidFactory() {}

    public static void setFactory(Factory newFactory) {
        factory = newFactory == null ? new Factory() {} : newFactory;
    }

    public static Fluid source(DyeColor color) {
        return factory.source().apply(color);
    }

    public static Fluid flowing(DyeColor color) {
        return factory.flowing().apply(color);
    }

    public interface Factory {

        default Function<DyeColor, Fluid> source() {
            return DyeFluid.Source::new;
        }

        default Function<DyeColor, Fluid> flowing() {
            return DyeFluid.Flowing::new;
        }
    }
}
