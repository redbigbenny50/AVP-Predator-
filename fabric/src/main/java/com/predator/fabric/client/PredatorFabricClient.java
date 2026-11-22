package com.predator.fabric.client;

import com.predator.client.PredatorClient;
import com.predator.client.gui.MudOverlayRenderer;
import com.predator.client.screen.GauntletScreen;
import com.predator.common.registry.init.PredatorMenuTypes;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class PredatorFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // Nov 7 - Fabric's half of the dye liquids: their still/flow textures (NeoForge takes them from the FluidType).
        // Without this they flow but draw as the missing texture.
        for (var color : net.minecraft.world.item.DyeColor.values()) {
            net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry.INSTANCE.register(
                com.predator.common.gameplay.dye.DyeFluids.source(color).get(),
                com.predator.common.gameplay.dye.DyeFluids.flowing(color).get(),
                new net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        com.predator.Predator.MOD_ID,
                        "block/dye/" + color.getName() + "_dye_still"
                    ),
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        com.predator.Predator.MOD_ID,
                        "block/dye/" + color.getName() + "_dye_flow"
                    ),
                    0xFFFFFFFF
                )
            );
        }

        PredatorClient.initialize();
        // Nov 9 - biome water colour on the water pieces' water faces (BLib has no block-colour hook).
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register(
            com.predator.client.render.block.WaterPieceColors::color,
            com.predator.client.render.block.WaterPieceColors.blocks()
        );
        // ⚠⚠ SCREEN BINDING LIVES HERE for the same reason — registerMenuScreen names
        // MenuScreens.ScreenConstructor, package-private in the vanilla :common compiles against.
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
        // Nov 8 - the worshipper workstations. The Armorer Table is a catalog table: the Wright Table's own screen.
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
        // Nov 8 - the arena's three screens. registerMenuScreen returns void, so each is its own call.
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::arenaAltar, com.predator.client.screen.arena.ArenaAltarScreen::new);
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::arenaLoadout, com.predator.client.screen.arena.ArenaLoadoutScreen::new);
        PredatorClient.MOD.registries()
            .registerMenuScreen(PredatorMenuTypes::arenaRewards, com.predator.client.screen.arena.ArenaRewardsScreen::new);

        HudRenderCallback.EVENT.register((guiGraphics, tickCounter) -> MudOverlayRenderer.render(guiGraphics));
    }
}
