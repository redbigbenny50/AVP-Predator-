package com.predator.common.registry.init.creative_mode_tab.initializer;

import net.minecraft.world.item.CreativeModeTab;

import java.util.function.Consumer;

/**
 * Nov 9 - the Furniture tab: the worshipper village's Wright furniture, decor, display stands and trophies (skull
 * stands and the xeno skulls), moved out of the blocks tab.
 */
public class FurnitureCreativeModeTabInitializer {

    public static final Consumer<CreativeModeTab.Output> OUTPUT_CONSUMER = output -> {
        com.predator.common.gameplay.wright.piece.StonePieces.ALL.forEach(block -> CreativeModeTabUtil.accept(output, block));
        // Nov 10 - the ovomorph pedestal, with the temple pieces.
        CreativeModeTabUtil.accept(output, com.predator.common.registry.init.item.PredatorBlockItems.OVOMORPH_PEDESTAL);
        com.predator.common.gameplay.wright.WrightBlocks.DECOR.forEach(block -> CreativeModeTabUtil.accept(output, block));
        com.predator.common.gameplay.wright.display.DisplayBlocks.ALL.forEach(block -> CreativeModeTabUtil.accept(output, block));
        // The skull stands, then the fifteen xeno skulls in caste order.
        com.predator.common.registry.init.item.PredatorBlockItems.SKULL_STAND_ITEMS.forEach(
            item -> CreativeModeTabUtil.accept(output, item)
        );
        com.predator.common.registry.init.item.PredatorBlockItems.XENO_SKULL_ITEMS.values()
            .forEach(item -> CreativeModeTabUtil.accept(output, item));
    };
}
