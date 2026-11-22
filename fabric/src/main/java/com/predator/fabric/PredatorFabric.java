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
        // Oct 24 - the music disc fragments in ancient city and dungeon chests (PredatorVanillaLoot, both loaders).
        net.fabricmc.fabric.api.loot.v3.LootTableEvents.MODIFY.register((key, builder, source, provider) -> {
            if (!source.isBuiltin()) {
                return;
            }
            for (var pool : com.predator.common.data.loot.PredatorVanillaLoot.extraPools(key)) {
                builder.withPool(pool);
            }
        });

        // ⚠⚠ THE MenuType IS BUILT HERE, NOT IN :common. Its constructor is private in vanilla and its
        // MenuSupplier is package-private, and the common module compiles against UNPATCHED vanilla — an access
        // widener or transformer declared by this mod does not reach it. Proven the hard way: both files were
        // added and :common:compileJava failed identically. This module has the access, so this is where it goes.
        // ⚠ BEFORE Predator.initialize(), which is what flushes the registry.
        PredatorMenuTypes.registerGauntlet(() -> new MenuType<>(GauntletMenu::new, FeatureFlagSet.of()));

        // The creative-only yautja debug inventory — same reason it lives here: MenuType's constructor is not
        // reachable from :common. ⚠ Also BEFORE Predator.initialize().
        PredatorMenuTypes.registerYautjaInventory(
            () -> new MenuType<>(com.predator.common.gameplay.debug.yautja.YautjaInventoryMenu::new, FeatureFlagSet.of())
        );

        // A skinned corpse bigger than a six-row chest — same reason as the two above. ⚠ Also BEFORE
        // Predator.initialize().
        PredatorMenuTypes.registerCorpseScroll(
            () -> new MenuType<>(com.predator.common.gameplay.menu.CorpseScrollMenu::new, FeatureFlagSet.of())
        );

        // Nov 7 - the Wright Table, same reason as the three above. ⚠ Also BEFORE Predator.initialize().
        PredatorMenuTypes.registerWrightTable(
            () -> new MenuType<>(com.predator.common.gameplay.wright.WrightTableMenu::new, FeatureFlagSet.of())
        );
        PredatorMenuTypes.registerGathererStation(
            () -> new MenuType<>(com.predator.common.gameplay.gatherer.GathererStationMenu::new, FeatureFlagSet.of())
        );
        // Nov 8 - the Armorer, Metalsmith, Butcher, Spirit Totem and Tracker screens, in one call.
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
