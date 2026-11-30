package com.predator.common.registry.init.creative_mode_tab.initializer;

import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.world.item.CreativeModeTab;

import java.util.function.Consumer;

public class BlocksCreativeModeTabInitializer {

    public static final Consumer<CreativeModeTab.Output> OUTPUT_CONSUMER = output -> {
        // Nov 9 - the trip mine moved to the Combat tab with the grenades: it is yautja gear, not a building block.

        // Nov 29 - the Veritanium Block.
        CreativeModeTabUtil.accept(output, PredatorBlocks.VERITANIUM_BLOCK);

        // Oct 11 - the village stone set, red then grey: each family base, slab, stairs, wall, then the facing blocks.
        PredatorBlocks.VILLAGE_BLOCKS.forEach(block -> CreativeModeTabUtil.accept(output, block));

        // Nov 7 - the Wright Table, then its furniture in catalog order.
        CreativeModeTabUtil.accept(output, com.predator.common.gameplay.wright.WrightBlocks.WRIGHT_TABLE);
        CreativeModeTabUtil.accept(output, com.predator.common.gameplay.wright.WrightBlocks.MASON_TABLE);
        CreativeModeTabUtil.accept(output, com.predator.common.gameplay.wright.WrightBlocks.METALSMITH_TABLE);
        CreativeModeTabUtil.accept(output, com.predator.common.gameplay.wright.WrightBlocks.ARMORER_TABLE);
        CreativeModeTabUtil.accept(output, com.predator.common.gameplay.gatherer.GathererBlocks.GATHERER_STATION);
        // Nov 8 - the arena.
        CreativeModeTabUtil.accept(output, com.predator.common.gameplay.arena.ArenaBlocks.ARENA_ALTAR);
        CreativeModeTabUtil.accept(output, com.predator.common.gameplay.arena.ArenaBlocks.ARENA_TOTEM);
        // Nov 9 - statues, furniture, displays and trophies moved to their own tabs (Furniture, Statues).

        // Nov 7 - the sixteen dye buckets, in dye order.
        com.predator.common.gameplay.dye.DyeItems.buckets().forEach(item -> CreativeModeTabUtil.accept(output, item));
    };
}
