package com.predator.common.registry.init.creative_mode_tab.initializer;

import net.minecraft.world.item.CreativeModeTab;

import java.util.function.Consumer;

/**
 * Nov 9 - the Statues tab: the Mason's forty statues (weapon statues as their iron replica, the approved look), moved
 * out of the blocks tab.
 */
public class StatuesCreativeModeTabInitializer {

    public static final Consumer<CreativeModeTab.Output> OUTPUT_CONSUMER =
        output -> com.predator.common.registry.init.item.PredatorBlockItems.STATUE_ITEMS.forEach(
            item -> CreativeModeTabUtil.accept(output, item)
        );
}
