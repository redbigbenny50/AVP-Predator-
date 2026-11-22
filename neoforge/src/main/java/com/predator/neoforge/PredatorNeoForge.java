package com.predator.neoforge;

import com.predator.Predator;
import com.predator.common.gameplay.item.MudBucketInteractions;
import com.predator.common.gameplay.menu.GauntletMenu;
import com.predator.common.registry.init.PredatorMenuTypes;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@Mod(Predator.MOD_ID)
public class PredatorNeoForge {

    public PredatorNeoForge(net.neoforged.bus.api.IEventBus modBus) {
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

        // Nov 1 - item access for this mod's containers on NeoForge (hoppers, storage mods, pipes).
        modBus.addListener(com.predator.neoforge.storage.NeoForgeContainerItemHandlers::register);
        // Nov 7 - the dye liquids' FluidTypes and the factory that builds the NeoForge fluid subclasses. ⚠ Both
        // BEFORE Predator.initialize(), which builds the fluids.
        com.predator.neoforge.fluid.NeoForgeDyeFluids.register(modBus);
        com.predator.neoforge.fluid.NeoForgeDyeFluids.installFactory();
        Predator.initialize();
        NeoForge.EVENT_BUS.addListener(PredatorNeoForge::onRightClickBlock);
        // Nov 8 - the arena's no-storage rule for mods that call NeoForge's two-argument openMenu directly. Fires after
        // containerMenu is set, so the check sees the menu that actually opened (the vanilla hook covers everything
        // else).
        NeoForge.EVENT_BUS.addListener(PredatorNeoForge::onContainerOpen);

        // Oct 24 - the music disc fragments in ancient city and dungeon chests (PredatorNeoForgeLoot).
        com.predator.neoforge.loot.PredatorNeoForgeLoot.register();
    }

    private static void onContainerOpen(net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            com.predator.common.gameplay.arena.ArenaContainers.check(player);
        }
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        var result = MudBucketInteractions.fillMudBucket(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
        if (result.consumesAction()) {
            event.setCanceled(true);
            event.setCancellationResult(result);
        }
    }
}
