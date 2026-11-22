package com.predator.common.gameplay.dye;

import com.blib.api.common.registry.v1.BLibHolder;
import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.PushReaction;

import java.util.EnumMap;
import java.util.Map;

/** Per colour: the placed dye liquid {@code <color>_dye} and the dye cauldron {@code <color>_dye_cauldron}. */
public final class DyeBlocks {

    private static final Map<DyeColor, BLibHolder<DyeLiquidBlock>> LIQUIDS = new EnumMap<>(DyeColor.class);

    private static final Map<DyeColor, BLibHolder<DyeCauldronBlock>> CAULDRONS = new EnumMap<>(DyeColor.class);

    static {
        for (var color : DyeColor.values()) {
            LIQUIDS.put(
                color,
                PredatorBlocks.REGISTRY.createHolder(
                    color.getName() + "_dye",
                    () -> new DyeLiquidBlock(
                        color,
                        (FlowingFluid) DyeFluids.source(color).get(),
                        BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(color.getMapColor()).pushReaction(PushReaction.DESTROY)
                    )
                )
            );
            CAULDRONS.put(
                color,
                PredatorBlocks.REGISTRY.createHolder(
                    color.getName() + "_dye_cauldron",
                    () -> new DyeCauldronBlock(color, BlockBehaviour.Properties.ofFullCopy(Blocks.CAULDRON))
                )
            );
        }
    }

    private DyeBlocks() {}

    /** Loading this class queues the holders; called before the block registry flushes. */
    public static void bootstrap() {}

    public static BLibHolder<DyeLiquidBlock> liquid(DyeColor color) {
        return LIQUIDS.get(color);
    }

    public static BLibHolder<DyeCauldronBlock> cauldron(DyeColor color) {
        return CAULDRONS.get(color);
    }
}
