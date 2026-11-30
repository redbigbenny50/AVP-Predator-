package com.predator.common.network;

import com.blib.api.common.network.v1.NetworkHandler;
import com.blib.api.common.registry.v1.impl.BLibNetworkRegistry;
import com.predator.Predator;
import com.predator.common.network.packet.C2SArmGauntletPayload;
import com.predator.common.network.packet.C2SCyclePredatorVisionPayload;
import com.predator.common.network.packet.C2SDisarmGauntletPayload;
import com.predator.common.network.packet.C2SNetStruggleMashPayload;
import com.predator.common.network.packet.C2SOpenGauntletPayload;
import com.predator.common.network.packet.C2SToggleCloakPayload;
import com.predator.common.network.packet.C2SToggleGauntletCloakPayload;

public class PredatorServerPacketHandlerRegistry {

    private static final BLibNetworkRegistry REGISTRY = Predator.MOD.registries().createNetworkRegistry();

    public static void initialize() {
        // Nov 8 - the arena loadout editor's NAME field.
        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                com.predator.common.network.packet.C2SArenaLoadoutNamePayload.TYPE,
                com.predator.common.network.packet.C2SArenaLoadoutNamePayload.CODEC,
                (payload, player) -> {
                    if (player instanceof net.minecraft.server.level.ServerPlayer server) {
                        com.predator.common.gameplay.arena.menu.ArenaMenuSync.onName(server, payload.containerId(), payload.name());
                    }
                }
            )
        );

        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                com.predator.common.network.packet.C2SHandCasterPayload.TYPE,
                com.predator.common.network.packet.C2SHandCasterPayload.CODEC,
                PredatorServerListener::handleHandCasterPayload
            )
        );

        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                com.predator.common.network.packet.C2SShoulderCasterPayload.TYPE,
                com.predator.common.network.packet.C2SShoulderCasterPayload.CODEC,
                PredatorServerListener::handleShoulderCasterPayload
            )
        );

        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                C2SArmGauntletPayload.TYPE,
                C2SArmGauntletPayload.CODEC,
                PredatorServerListener::handleArmGauntletPayload
            )
        );
        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                C2SDisarmGauntletPayload.TYPE,
                C2SDisarmGauntletPayload.CODEC,
                PredatorServerListener::handleDisarmGauntletPayload
            )
        );
        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                C2SOpenGauntletPayload.TYPE,
                C2SOpenGauntletPayload.CODEC,
                PredatorServerListener::handleOpenGauntletPayload
            )
        );

        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                C2SToggleGauntletCloakPayload.TYPE,
                C2SToggleGauntletCloakPayload.CODEC,
                PredatorServerListener::handleToggleGauntletCloakPayload
            )
        );

        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                C2SNetStruggleMashPayload.TYPE,
                C2SNetStruggleMashPayload.CODEC,
                PredatorServerListener::handleNetStruggleMashPayload
            )
        );

        // Nov 29 - the faction hub's clans page.
        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                com.predator.common.network.packet.C2SClanHubRequestPayload.TYPE,
                com.predator.common.network.packet.C2SClanHubRequestPayload.CODEC,
                PredatorServerListener::handleClanHubRequestPayload
            )
        );
        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                com.predator.common.network.packet.C2SShopBuyPayload.TYPE,
                com.predator.common.network.packet.C2SShopBuyPayload.CODEC,
                PredatorServerListener::handleShopBuyPayload
            )
        );
        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                com.predator.common.network.packet.C2SHuntChoicePayload.TYPE,
                com.predator.common.network.packet.C2SHuntChoicePayload.CODEC,
                PredatorServerListener::handleHuntChoicePayload
            )
        );
        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                com.predator.common.network.packet.C2SShopSellPayload.TYPE,
                com.predator.common.network.packet.C2SShopSellPayload.CODEC,
                PredatorServerListener::handleShopSellPayload
            )
        );

        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                C2SCyclePredatorVisionPayload.TYPE,
                C2SCyclePredatorVisionPayload.CODEC,
                PredatorServerListener::handleCyclePredatorVisionPayload
            )
        );

        REGISTRY.registerPacketHandler(
            new NetworkHandler.FromClient<>(
                C2SToggleCloakPayload.TYPE,
                C2SToggleCloakPayload.CODEC,
                PredatorServerListener::handleToggleCloakPayload
            )
        );
    }
}
