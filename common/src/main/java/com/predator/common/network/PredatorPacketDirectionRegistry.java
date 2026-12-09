package com.predator.common.network;

import com.blib.api.common.network.v1.PacketDirection;
import com.blib.api.common.registry.v1.impl.BLibNetworkRegistry;
import com.predator.Predator;
import com.predator.common.network.packet.C2SArmGauntletPayload;
import com.predator.common.network.packet.C2SCyclePredatorVisionPayload;
import com.predator.common.network.packet.C2SDisarmGauntletPayload;
import com.predator.common.network.packet.C2SNetStruggleMashPayload;
import com.predator.common.network.packet.C2SOpenGauntletPayload;
import com.predator.common.network.packet.C2SToggleCloakPayload;
import com.predator.common.network.packet.C2SToggleGauntletCloakPayload;
import com.predator.common.network.packet.S2CCasterChargePayload;
import com.predator.common.network.packet.S2CCloakStatePayload;
import com.predator.common.network.packet.S2CMudStatePayload;
import com.predator.common.network.packet.S2CNetStatePayload;
import com.predator.common.network.packet.S2COpenGauntletDisarmPayload;
import com.predator.common.network.packet.S2CPlasmaFlashPayload;

public class PredatorPacketDirectionRegistry {

    private static final BLibNetworkRegistry REGISTRY = Predator.MOD.registries().createNetworkRegistry();

    public static void initialize() {
        // Arena screens: their lists out, the loadout name back.
        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(
                com.predator.common.network.packet.S2CArenaMenuPayload.TYPE,
                com.predator.common.network.packet.S2CArenaMenuPayload.CODEC
            )
        );
        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(
                com.predator.common.network.packet.C2SArenaLoadoutNamePayload.TYPE,
                com.predator.common.network.packet.C2SArenaLoadoutNamePayload.CODEC
            )
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(C2SCyclePredatorVisionPayload.TYPE, C2SCyclePredatorVisionPayload.CODEC)
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(C2SToggleCloakPayload.TYPE, C2SToggleCloakPayload.CODEC)
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(S2CCloakStatePayload.TYPE, S2CCloakStatePayload.CODEC)
        );

        // One direction per call. A missing registration crashes Fabric at the main entrypoint.
        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(S2CCasterChargePayload.TYPE, S2CCasterChargePayload.CODEC)
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(S2CMudStatePayload.TYPE, S2CMudStatePayload.CODEC)
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(S2CNetStatePayload.TYPE, S2CNetStatePayload.CODEC)
        );

        // Faction hub clans page: request, and the honor and hunts-won reply.
        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(
                com.predator.common.network.packet.C2SClanHubRequestPayload.TYPE,
                com.predator.common.network.packet.C2SClanHubRequestPayload.CODEC
            )
        );
        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(
                com.predator.common.network.packet.C2SShopBuyPayload.TYPE,
                com.predator.common.network.packet.C2SShopBuyPayload.CODEC
            )
        );
        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(
                com.predator.common.network.packet.C2SShopSellPayload.TYPE,
                com.predator.common.network.packet.C2SShopSellPayload.CODEC
            )
        );
        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(
                com.predator.common.network.packet.C2SHuntChoicePayload.TYPE,
                com.predator.common.network.packet.C2SHuntChoicePayload.CODEC
            )
        );
        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(
                com.predator.common.network.packet.S2CClanHubDataPayload.TYPE,
                com.predator.common.network.packet.S2CClanHubDataPayload.CODEC
            )
        );
        // Clan History page record.
        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(
                com.predator.common.network.packet.S2CClanHistoryPayload.TYPE,
                com.predator.common.network.packet.S2CClanHistoryPayload.CODEC
            )
        );

        // Veritanium Shackles: which mobs are bound.
        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(
                com.predator.common.network.packet.S2CShackleStatePayload.TYPE,
                com.predator.common.network.packet.S2CShackleStatePayload.CODEC
            )
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(C2SNetStruggleMashPayload.TYPE, C2SNetStruggleMashPayload.CODEC)
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(C2SOpenGauntletPayload.TYPE, C2SOpenGauntletPayload.CODEC)
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(C2SArmGauntletPayload.TYPE, C2SArmGauntletPayload.CODEC)
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(C2SDisarmGauntletPayload.TYPE, C2SDisarmGauntletPayload.CODEC)
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(S2COpenGauntletDisarmPayload.TYPE, S2COpenGauntletDisarmPayload.CODEC)
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(S2CPlasmaFlashPayload.TYPE, S2CPlasmaFlashPayload.CODEC)
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(
                com.predator.common.network.packet.S2CDestructLaughPayload.TYPE,
                com.predator.common.network.packet.S2CDestructLaughPayload.CODEC
            )
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(
                com.predator.common.network.packet.S2CHunterGlimpsePayload.TYPE,
                com.predator.common.network.packet.S2CHunterGlimpsePayload.CODEC
            )
        );

        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(C2SToggleGauntletCloakPayload.TYPE, C2SToggleGauntletCloakPayload.CODEC)
        );
        // Every payload needs a direction here before its handler is registered: on Fabric, a receiver for an
        // unregistered
        // payload is a hard error at the main entrypoint (NeoForge tolerates it).
        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(
                com.predator.common.network.packet.C2SHandCasterPayload.TYPE,
                com.predator.common.network.packet.C2SHandCasterPayload.CODEC
            )
        );
        // Shoulder caster: trigger and target up, charge and target down to everyone watching.
        REGISTRY.registerPacketDirection(
            new PacketDirection.C2S<>(
                com.predator.common.network.packet.C2SShoulderCasterPayload.TYPE,
                com.predator.common.network.packet.C2SShoulderCasterPayload.CODEC
            )
        );
        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(
                com.predator.common.network.packet.S2CShoulderCasterPayload.TYPE,
                com.predator.common.network.packet.S2CShoulderCasterPayload.CODEC
            )
        );
        // Who is attacking the shooter, to the shooter: the auto lock's priority and auto fire's only targets.
        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(
                com.predator.common.network.packet.S2CShoulderCasterThreatsPayload.TYPE,
                com.predator.common.network.packet.S2CShoulderCasterThreatsPayload.CODEC
            )
        );
        // The predMaskHud game rule, to each player.
        REGISTRY.registerPacketDirection(
            new PacketDirection.S2C<>(
                com.predator.common.network.packet.S2CMaskHudPayload.TYPE,
                com.predator.common.network.packet.S2CMaskHudPayload.CODEC
            )
        );
    }
}
