package com.predator.common.registry.init.creative_mode_tab.initializer;

import net.minecraft.world.item.CreativeModeTab;

import java.util.function.Consumer;

/** The Statues tab: the Mason's forty statues (weapon statues shown as their iron replica). */
public class StatuesCreativeModeTabInitializer {

    public static final Consumer<CreativeModeTab.Output> OUTPUT_CONSUMER =
        output -> com.predator.common.registry.init.item.PredatorBlockItems.STATUE_ITEMS.forEach(
            item -> CreativeModeTabUtil.accept(output, item)
        );
}
