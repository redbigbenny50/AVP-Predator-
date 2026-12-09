package com.predator.neoforge.client;

import com.predator.Predator;
import com.predator.client.PredatorClient;
import com.predator.client.gui.MudOverlayRenderer;
import com.predator.client.screen.GauntletScreen;
import com.predator.common.registry.init.PredatorMenuTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Predator.MOD_ID, dist = Dist.CLIENT)
public class PredatorNeoForgeClient {

    public PredatorNeoForgeClient(net.neoforged.bus.api.IEventBus modBus, net.neoforged.fml.ModContainer container) {
        PredatorClient.initialize();
        // The mod list's Config button (and Configured, which reads the same hook) opens the settings screen on this
        // page.
        container.registerExtensionPoint(
            net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
            (ignoredContainer, parent) -> com.blib.api.client.settings.v1.SettingsScreen.forConfigButton("predator", parent)
        );
        // Biome water colour on the water pieces' water faces (BLib has no block-colour hook).
        modBus.addListener(
            (net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event) -> event.register(
                com.predator.client.render.block.WaterPieceColors::color,
                com.predator.client.render.block.WaterPieceColors.blocks()
            )
        );
        // Screen binding lives here: registerMenuScreen names MenuScreens.ScreenConstructor, which is package-private
        // in the vanilla jar :common compiles against.
        PredatorClient.MOD.registries().registerMenuScreen(PredatorMenuTypes::gauntlet, GauntletScreen::new);
        PredatorClient.MOD.registries()
            .registerMenuScreen(
                PredatorMenuTypes::yautjaInventory,
                com.predator.client.screen.debug.YautjaInventoryScreen::new
            );
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::corpseScroll, com.predator.client.screen.CorpseScrollScreen::new);
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::wrightTable, com.predator.client.screen.WrightTableScreen::new);
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::gathererStation, com.predator.client.screen.GathererStationScreen::new);
        // The worshipper workstations. The Armorer Table is a catalog table and uses the Wright Table's screen.
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::armorerTable, com.predator.client.screen.WrightTableScreen::new);
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::masonTable, com.predator.client.screen.WrightTableScreen::new);
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::metalsmithTable, com.predator.client.screen.MetalsmithScreen::new);
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::butcherBlock, com.predator.client.screen.ButcherScreen::new);
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::spiritTotem, com.predator.client.screen.SpiritTotemScreen::new);
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::trackerTable, com.predator.client.screen.TrackerScreen::new);
        // The arena's three screens. registerMenuScreen returns void, so each is its own call.
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::arenaAltar, com.predator.client.screen.arena.ArenaAltarScreen::new);
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::arenaLoadout, com.predator.client.screen.arena.ArenaLoadoutScreen::new);
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::arenaRewards, com.predator.client.screen.arena.ArenaRewardsScreen::new);

        NeoForge.EVENT_BUS.addListener(PredatorNeoForgeClient::onRenderGui);
    }

    private static void onRenderGui(RenderGuiEvent.Post event) {
        MudOverlayRenderer.render(event.getGuiGraphics());
    }
}
