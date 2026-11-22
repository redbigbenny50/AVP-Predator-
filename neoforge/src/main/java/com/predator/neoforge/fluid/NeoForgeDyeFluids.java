package com.predator.neoforge.fluid;

import com.predator.Predator;
import com.predator.common.gameplay.dye.DyeFluid;
import com.predator.common.gameplay.dye.DyeFluidFactory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * NeoForge's half of the dye liquids: one FluidType per colour (NeoForge requires one on every fluid) carrying its
 * still/flow textures, and the factory that makes common code build these subclasses. Same pattern as avp_human's
 * NeoForgeLatexFluid. ⚠ register() and installFactory() must both run BEFORE Predator.initialize().
 */
public final class NeoForgeDyeFluids {

    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(
        NeoForgeRegistries.Keys.FLUID_TYPES,
        Predator.MOD_ID
    );

    private static final Map<DyeColor, Supplier<FluidType>> TYPES = new EnumMap<>(DyeColor.class);

    static {
        for (var color : DyeColor.values()) {
            var still = ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "block/dye/" + color.getName() + "_dye_still");
            var flow = ResourceLocation.fromNamespaceAndPath(Predator.MOD_ID, "block/dye/" + color.getName() + "_dye_flow");
            TYPES.put(
                color,
                FLUID_TYPES.register(
                    color.getName() + "_dye",
                    () -> new FluidType(
                        FluidType.Properties.create()
                            .density(1000)
                            .viscosity(1000)
                            .canDrown(true)
                            .canSwim(true)
                            .canExtinguish(true)
                            .supportsBoating(true)
                            // Nov 8 - dye counts as water, so it keeps farmland wet like water does. On Fabric that
                            // comes from
                            // the minecraft:water tag; NeoForge asks the FluidType instead, and its default is "no".
                            .canHydrate(true)
                            // Never makes new sources (the default, stated so nobody flips it): no infinite dye.
                            .canConvertToSource(false)
                            // ⚠ 1.0, not NeoForge's default 0.5: Fabric has no fall modifier, and falls must hurt the
                            // same on
                            // both loaders (avp_human found this with latex).
                            .fallDistanceModifier(1.0F)
                    ) {

                        @Override
                        public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                            consumer.accept(new IClientFluidTypeExtensions() {

                                @Override
                                public ResourceLocation getStillTexture() {
                                    return still;
                                }

                                @Override
                                public ResourceLocation getFlowingTexture() {
                                    return flow;
                                }

                                @Override
                                public int getTintColor() {
                                    // The textures are already coloured.
                                    return 0xFFFFFFFF;
                                }
                            });
                        }
                    }
                )
            );
        }
    }

    private NeoForgeDyeFluids() {}

    public static void register(IEventBus modBus) {
        FLUID_TYPES.register(modBus);
    }

    public static void installFactory() {
        DyeFluidFactory.setFactory(new DyeFluidFactory.Factory() {

            @Override
            public Function<DyeColor, Fluid> source() {
                return Source::new;
            }

            @Override
            public Function<DyeColor, Fluid> flowing() {
                return Flowing::new;
            }
        });
    }

    public static final class Source extends DyeFluid.Source {

        public Source(DyeColor color) {
            super(color);
        }

        @Override
        public FluidType getFluidType() {
            return TYPES.get(color).get();
        }
    }

    public static final class Flowing extends DyeFluid.Flowing {

        public Flowing(DyeColor color) {
            super(color);
        }

        @Override
        public FluidType getFluidType() {
            return TYPES.get(color).get();
        }
    }
}
