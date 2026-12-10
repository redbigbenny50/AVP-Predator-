package com.predator.fabric;

import com.predator.Predator;
import com.predator.common.gameplay.item.MudBucketInteractions;
import com.predator.common.gameplay.menu.GauntletMenu;
import com.predator.common.registry.init.PredatorMenuTypes;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;

public class PredatorFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        // The music disc fragments in ancient city and dungeon chests (PredatorVanillaLoot, both loaders).
        net.fabricmc.fabric.api.loot.v3.LootTableEvents.MODIFY.register((key, builder, source, provider) -> {
            // Every table, a data pack's replacement included, as NeoForge's loot event does: the built-in-only check
            // meant a pack that replaced a vanilla table lost these on Fabric only.
            for (var pool : com.predator.common.data.loot.PredatorVanillaLoot.extraPools(key)) {
                builder.withPool(pool);
            }
        });

        // MenuTypes are built here, not in :common: the constructor is private and :common compiles against
        // unpatched vanilla. Must run before Predator.initialize(), which flushes the registry.
        PredatorMenuTypes.registerGauntlet(() -> new MenuType<>(GauntletMenu::new, FeatureFlagSet.of()));

        // The creative-only yautja debug inventory; same reason, also before Predator.initialize().
        PredatorMenuTypes.registerYautjaInventory(
            () -> new MenuType<>(com.predator.common.gameplay.debug.yautja.YautjaInventoryMenu::new, FeatureFlagSet.of())
        );

        // A skinned corpse bigger than a six-row chest; same reason, also before Predator.initialize().
        PredatorMenuTypes.registerCorpseScroll(
            () -> new MenuType<>(com.predator.common.gameplay.menu.CorpseScrollMenu::new, FeatureFlagSet.of())
        );

        // The Wright Table; same reason, also before Predator.initialize().
        PredatorMenuTypes.registerWrightTable(
            () -> new MenuType<>(com.predator.common.gameplay.wright.WrightTableMenu::new, FeatureFlagSet.of())
        );
        PredatorMenuTypes.registerGathererStation(
            () -> new MenuType<>(com.predator.common.gameplay.gatherer.GathererStationMenu::new, FeatureFlagSet.of())
        );
        // The Armorer, Metalsmith, Butcher, Spirit Totem and Tracker screens, in one call.
        PredatorMenuTypes.registerWorkstations(new PredatorMenuTypes.MenuMaker() {

            @Override
            public <T extends net.minecraft.world.inventory.AbstractContainerMenu> MenuType<T> make(MenuType.MenuSupplier<T> supplier) {
                return new MenuType<>(supplier, FeatureFlagSet.of());
            }
        });

        Predator.initialize();
        UseBlockCallback.EVENT.register(MudBucketInteractions::fillMudBucket);
    }
}
