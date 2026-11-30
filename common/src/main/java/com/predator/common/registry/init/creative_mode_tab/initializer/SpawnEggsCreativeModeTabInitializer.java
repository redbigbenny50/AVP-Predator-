package com.predator.common.registry.init.creative_mode_tab.initializer;

import com.predator.common.registry.init.item.block.PredatorSpawnEggItems;
import net.minecraft.world.item.CreativeModeTab;

import java.util.function.Consumer;

public class SpawnEggsCreativeModeTabInitializer {

    public static final Consumer<CreativeModeTab.Output> OUTPUT_CONSUMER = output -> {
        // Nov 23 - the yautja eggs in rank order; the classic egg is the Blooded one. The Wolf (a Champion) last.
        CreativeModeTabUtil.accept(output, PredatorSpawnEggItems.YAUTJA_UNBLOODED_SPAWN_EGG);
        CreativeModeTabUtil.accept(output, PredatorSpawnEggItems.YAUTJA_YOUNGBLOOD_SPAWN_EGG);
        CreativeModeTabUtil.accept(output, PredatorSpawnEggItems.YAUTJA_SPAWN_EGG);
        CreativeModeTabUtil.accept(output, PredatorSpawnEggItems.YAUTJA_ELITE_SPAWN_EGG);
        CreativeModeTabUtil.accept(output, PredatorSpawnEggItems.YAUTJA_ELDER_SPAWN_EGG);
        CreativeModeTabUtil.accept(output, PredatorSpawnEggItems.YAUTJA_CLAN_LEADER_SPAWN_EGG);
        CreativeModeTabUtil.accept(output, PredatorSpawnEggItems.YAUTJA_ANCIENT_SPAWN_EGG);
        CreativeModeTabUtil.accept(output, PredatorSpawnEggItems.YAUTJA_WOLF_SPAWN_EGG);
        CreativeModeTabUtil.accept(output, PredatorSpawnEggItems.WORSHIPPER_SPAWN_EGG);
        CreativeModeTabUtil.accept(output, PredatorSpawnEggItems.WARRIOR_SPAWN_EGG);
    };
}
