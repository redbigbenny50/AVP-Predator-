package com.predator.common.gameplay.dye;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.predator.Predator;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.material.Fluid;

import java.util.EnumMap;
import java.util.Map;

/** The sixteen dye liquids: {@code <color>_dye} (source) and {@code flowing_<color>_dye}. */
public final class DyeFluids {

    public static final BLibRegistry<Fluid> REGISTRY = Predator.MOD.registries().create(BuiltInRegistries.FLUID);

    private static final Map<DyeColor, BLibHolder<Fluid>> SOURCES = new EnumMap<>(DyeColor.class);

    private static final Map<DyeColor, BLibHolder<Fluid>> FLOWING = new EnumMap<>(DyeColor.class);

    static {
        for (var color : DyeColor.values()) {
            SOURCES.put(color, REGISTRY.createHolder(color.getName() + "_dye", () -> DyeFluidFactory.source(color)));
            FLOWING.put(color, REGISTRY.createHolder("flowing_" + color.getName() + "_dye", () -> DyeFluidFactory.flowing(color)));
        }
    }

    private DyeFluids() {}

    public static BLibHolder<Fluid> source(DyeColor color) {
        return SOURCES.get(color);
    }

    public static BLibHolder<Fluid> flowing(DyeColor color) {
        return FLOWING.get(color);
    }

    public static void initialize() {
        REGISTRY.registerAll();
    }
}
