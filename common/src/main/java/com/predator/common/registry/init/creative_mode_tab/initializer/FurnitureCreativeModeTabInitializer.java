package com.predator.common.registry.init.creative_mode_tab.initializer;

import net.minecraft.world.item.CreativeModeTab;

import java.util.function.Consumer;

/**
 * The Furniture tab: the worshipper village's Wright furniture, decor, display stands, skull stands and xeno skulls.
 */
public class FurnitureCreativeModeTabInitializer {

    public static final Consumer<CreativeModeTab.Output> OUTPUT_CONSUMER = output -> {
        com.predator.common.gameplay.wright.piece.StonePieces.ALL.forEach(block -> CreativeModeTabUtil.accept(output, block));
        // The ovomorph pedestal, with the temple pieces.
        CreativeModeTabUtil.accept(output, com.predator.common.registry.init.item.PredatorBlockItems.OVOMORPH_PEDESTAL);
        com.predator.common.gameplay.wright.WrightBlocks.DECOR.forEach(block -> CreativeModeTabUtil.accept(output, block));
        com.predator.common.gameplay.wright.display.DisplayBlocks.ALL.forEach(block -> CreativeModeTabUtil.accept(output, block));
        // An empty platter; its meats go on in play.
        CreativeModeTabUtil.accept(output, com.predator.common.registry.init.item.PredatorBlockItems.HUNTERS_FEAST);
        // The skull stands, then the xeno skulls in caste order, then the boss heads and trophies.
        com.predator.common.registry.init.item.PredatorBlockItems.SKULL_STAND_ITEMS.forEach(
            item -> CreativeModeTabUtil.accept(output, item)
        );
        com.predator.common.registry.init.item.PredatorBlockItems.XENO_SKULL_ITEMS.values()
            .forEach(item -> CreativeModeTabUtil.accept(output, item));
    };
}
