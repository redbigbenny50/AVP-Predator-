package com.predator.common.network;

import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehaviors;
import com.predator.common.gameplay.block.entity.GauntletBlockEntity;
import com.predator.common.gameplay.cloak.PredatorCloakManager;
import com.predator.common.gameplay.component.PredatorVisionMode;
import com.predator.common.gameplay.gauntlet.destruct.GauntletSelfDestruct;
import com.predator.common.gameplay.item.GauntletItem;
import com.predator.common.gameplay.menu.GauntletContents;
import com.predator.common.gameplay.net.NetStruggle;
import com.predator.common.network.packet.C2SArmGauntletPayload;
import com.predator.common.network.packet.C2SCyclePredatorVisionPayload;
import com.predator.common.network.packet.C2SDisarmGauntletPayload;
import com.predator.common.network.packet.C2SNetStruggleMashPayload;
import com.predator.common.network.packet.C2SOpenGauntletPayload;
import com.predator.common.network.packet.C2SToggleCloakPayload;
import com.predator.common.network.packet.C2SToggleGauntletCloakPayload;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.PredatorGameRules;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorArmorItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

public class PredatorServerListener {

    private PredatorServerListener() {
        throw new UnsupportedOperationException();
    }

    /** The hand caster's trigger. Everything is decided server-side; see HandCasterItem. */
    public static void handleHandCasterPayload(com.predator.common.network.packet.C2SHandCasterPayload payload, Player player) {
        // A spectator fires nothing.
        if (player.isSpectator()) {
            return;
        }

        switch (payload.action()) {
            case com.predator.common.network.packet.C2SHandCasterPayload.PRESS -> com.predator.common.gameplay.item.HandCasterItem
                .startCharge(player);
            case com.predator.common.network.packet.C2SHandCasterPayload.RELEASE -> com.predator.common.gameplay.item.HandCasterItem
                .release(
                    player,
                    payload.hasTip() ? new net.minecraft.world.phys.Vec3(payload.tipX(), payload.tipY(), payload.tipZ()) : null
                );
            default -> com.predator.common.gameplay.item.HandCasterItem.cancel(player);
        }
    }

    /** The shoulder caster's trigger and target. Everything is decided server-side; see ShoulderCaster. */
    public static void handleShoulderCasterPayload(com.predator.common.network.packet.C2SShoulderCasterPayload payload, Player player) {
        if (player.isSpectator()) {
            return;
        }

        switch (payload.action()) {
            case com.predator.common.network.packet.C2SShoulderCasterPayload.PRESS ->
                com.predator.common.gameplay.item.gauntlet.ShoulderCaster
                    .press(player);
            case com.predator.common.network.packet.C2SShoulderCasterPayload.RELEASE ->
                com.predator.common.gameplay.item.gauntlet.ShoulderCaster
                    .release(player);
            case com.predator.common.network.packet.C2SShoulderCasterPayload.TARGET ->
                com.predator.common.gameplay.item.gauntlet.ShoulderCaster
                    .target(player, payload.targetId(), payload.locked());
            case com.predator.common.network.packet.C2SShoulderCasterPayload.TOGGLE_TARGETING ->
                com.predator.common.gameplay.item.gauntlet.ShoulderCaster
                    .toggleTargeting(player);
            case com.predator.common.network.packet.C2SShoulderCasterPayload.STAND_DOWN ->
                com.predator.common.gameplay.item.gauntlet.ShoulderCaster
                    .standDown(player);
            default -> com.predator.common.gameplay.item.gauntlet.ShoulderCaster.cancel(player);
        }
    }

    /** The worn GUI's panels: arm (four 9s) or cancel. Only a worn, not-yet-counting gauntlet. */
    public static void handleArmGauntletPayload(C2SArmGauntletPayload payload, Player player) {
        // A spectator may still cancel a countdown it started before it left its body.
        if (player.isSpectator() && payload.mode() != C2SArmGauntletPayload.CANCEL) {
            return;
        }

        var gauntlet = GauntletItem.equipped(player);

        if (gauntlet.isEmpty() || GauntletSelfDestruct.isCounting(gauntlet)) {
            return;
        }

        // Rule off: said twice on purpose, as a popup and in chat.
        if (!PredatorGameRules.isSelfDestructEnabled(player.level()) && payload.mode() != C2SArmGauntletPayload.CANCEL) {
            var message = Component.translatable("gauntlet.avp_predator.destruct.disabled");

            player.displayClientMessage(message, true);
            player.displayClientMessage(message, false);
            return;
        }

        switch (payload.mode()) {
            case C2SArmGauntletPayload.ARM -> {
                GauntletSelfDestruct.arm(player, gauntlet);
                player.displayClientMessage(Component.translatable("gauntlet.avp_predator.destruct.armed"), false);
            }
            case C2SArmGauntletPayload.CANCEL -> {
                if (GauntletSelfDestruct.cancelArming(gauntlet)) {
                    player.displayClientMessage(Component.translatable("gauntlet.avp_predator.destruct.cancelled"), true);
                }
            }
            default -> {
                // PROBE: enabled, nothing to say.
            }
        }
    }

    /** A disarm attempt on a placed gauntlet. The server holds the code; the client only sends what it typed. */
    public static void handleDisarmGauntletPayload(C2SDisarmGauntletPayload payload, Player player) {
        // A spectator or a dead player cannot touch the gauntlet's keypad.
        if (player.isSpectator() || !player.isAlive() || !(player.level() instanceof ServerLevel level)) {
            return;
        }

        var pos = BlockPos.of(payload.blockPos());

        if (player.distanceToSqr(pos.getCenter()) > 64.0 || !(level.getBlockEntity(pos) instanceof GauntletBlockEntity entity)) {
            return;
        }

        if (GauntletSelfDestruct.tryDisarm(level, entity.getGauntlet(), payload.code())) {
            entity.setChanged();
            level.sendBlockUpdated(pos, entity.getBlockState(), entity.getBlockState(), 3);
            level.playSound(null, pos, PredatorSoundEvents.GAUNTLET_DESTRUCT_ARMED_CANCEL.get(), SoundSource.BLOCKS, 1.6F, 1.0F);
            player.displayClientMessage(Component.translatable("gauntlet.avp_predator.destruct.disarmed"), true);
        }
    }

    /** Opens the gauntlet menu. The server finds the worn gauntlet itself; the payload carries nothing. */
    public static void handleOpenGauntletPayload(C2SOpenGauntletPayload payload, Player player) {
        // A spectator keeps the worn gauntlet but must not open it: the door clip and sound would give them away.
        if (player.isSpectator()) {
            return;
        }

        var gauntlet = GauntletItem.equipped(player);

        if (gauntlet.isEmpty()) {
            return;
        }

        player.openMenu(GauntletItem.provider(gauntlet));

        // The wrist door opens for everyone, from the server, so people nearby see the wearer open it. Held: the clip
        // stays open until close is sent from the menu's removed().
        GauntletItem.syncClip(player, "open", AzPlayBehaviors.HOLD_ON_LAST_FRAME);
        // With the clip, not from the screen: everyone who can see the wearer hears the door.
        player.level().playSound(null, player.blockPosition(), PredatorSoundEvents.GAUNTLET_OPEN.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /**
     * Toggles the cloak seated in the gauntlet. Re-checks the housing server-side: a lying client would otherwise get a
     * free cloak.
     */
    public static void handleToggleGauntletCloakPayload(C2SToggleGauntletCloakPayload payload, Player player) {
        // A spectator toggles nothing: the cloak sound plays to everyone nearby.
        if (player.isSpectator()) {
            return;
        }

        var gauntlet = GauntletItem.equipped(player);

        if (gauntlet.isEmpty()) {
            return;
        }

        var contents = new GauntletContents(gauntlet);

        if (contents.getItem(GauntletContents.CLOAK_SLOT).isEmpty()) {
            player.displayClientMessage(Component.translatable("gauntlet.avp_predator.no_cloak"), true);

            return;
        }

        // ServerPlayer specifically: the cloak manager syncs state to trackers.
        if (player instanceof ServerPlayer serverPlayer) {
            PredatorCloakManager.toggle(serverPlayer);
        }
    }

    /** The faction hub's clans page: this player's own honor and hunts won, nobody else's. */
    public static void handleClanHubRequestPayload(
        com.predator.common.network.packet.C2SClanHubRequestPayload payload,
        Player player
    ) {
        if (player instanceof ServerPlayer serverPlayer) {
            var server = serverPlayer.getServer();
            var honor = com.predator.common.gameplay.hunt.HonorLedger.get(server).entry(serverPlayer.getUUID()).honor();
            var won = com.predator.common.gameplay.hunt.HuntLedger.get(server).entry(serverPlayer.getUUID()).huntsWon();
            var rep = com.predator.common.gameplay.clan.ClanReputation.points(
                serverPlayer,
                com.predator.common.gameplay.clan.YautjaClan.JUNGLE
            );
            var sold = com.predator.common.gameplay.clan.ClanReputation.usedToday(serverPlayer, "trophy_honor");
            var hunts = com.predator.common.gameplay.hunt.HuntChallenges.hubState(serverPlayer);
            com.predator.Predator.MOD.networking()
                .sendToClient(
                    serverPlayer,
                    new com.predator.common.network.packet.S2CClanHubDataPayload(
                        honor,
                        won,
                        rep,
                        sold,
                        hunts.autoHunt(),
                        hunts.unlocked(),
                        hunts.busy(),
                        hunts.challenge(),
                        hunts.tierWait(),
                        hunts.championWait()
                    )
                );

            // The Clan History pages' "your history" (the Jungle and Midnight clans have pages).
            var entry = com.predator.common.gameplay.hunt.HuntLedger.get(server).entry(serverPlayer.getUUID());
            var kills = entry.clanKills(com.predator.common.gameplay.clan.YautjaClan.JUNGLE.id());
            var midnight = entry.clanKills(com.predator.common.gameplay.clan.YautjaClan.MIDNIGHT.id());
            com.predator.Predator.MOD.networking()
                .sendToClient(
                    serverPlayer,
                    new com.predator.common.network.packet.S2CClanHistoryPayload(
                        entry.huntsLost(),
                        entry.challengesWon(),
                        entry.challengesIssued(),
                        kills[0],
                        kills[1],
                        kills[2],
                        midnight[0],
                        midnight[1],
                        midnight[2]
                    )
                );
        }
    }

    /** The hunt box: turn the full-moon hunts off or on, or issue a challenge. */
    public static void handleHuntChoicePayload(com.predator.common.network.packet.C2SHuntChoicePayload payload, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (payload.action() == com.predator.common.network.packet.C2SHuntChoicePayload.TOGGLE_AUTO) {
                com.predator.common.gameplay.hunt.HuntChallenges.toggleAuto(serverPlayer);
            } else if (payload.action() == com.predator.common.network.packet.C2SHuntChoicePayload.CHALLENGE) {
                com.predator.common.gameplay.hunt.HuntChallenges.issue(serverPlayer, payload.choice());
            }

            handleClanHubRequestPayload(com.predator.common.network.packet.C2SClanHubRequestPayload.INSTANCE, player);
        }
    }

    /** A purchase from the honor exchange; the fresh numbers go straight back. */
    public static void handleShopBuyPayload(com.predator.common.network.packet.C2SShopBuyPayload payload, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            com.predator.common.gameplay.clan.HonorShop.buy(serverPlayer, payload.offer());
            handleClanHubRequestPayload(com.predator.common.network.packet.C2SClanHubRequestPayload.INSTANCE, player);
        }
    }

    /** A trophy sold to the honor exchange. */
    public static void handleShopSellPayload(com.predator.common.network.packet.C2SShopSellPayload payload, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            com.predator.common.gameplay.clan.HonorShop.sell(serverPlayer, payload.item());
            handleClanHubRequestPayload(com.predator.common.network.packet.C2SClanHubRequestPayload.INSTANCE, player);
        }
    }

    /** One struggle input from a netted player. The payload carries nothing; the server decides who is netted. */
    public static void handleNetStruggleMashPayload(C2SNetStruggleMashPayload payload, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            NetStruggle.onMash(serverPlayer);
        }
    }

    public static void handleCyclePredatorVisionPayload(C2SCyclePredatorVisionPayload payload, Player serverPlayer) {
        var helmet = serverPlayer.getItemBySlot(EquipmentSlot.HEAD);

        if (!helmet.is(PredatorArmorItems.JUNGLE_PREDATOR_HELMET.get())) {
            return;
        }

        var component = PredatorDataComponents.VISION_MODE.get();
        var current = helmet.getOrDefault(component, PredatorVisionMode.REGULAR);
        helmet.set(component, current.cycleNext());
    }

    /**
     * Left-click while holding a cloaking device. The held item is re-checked here; the packet carries no payload, so a
     * spoofed one buys nothing.
     */
    public static void handleToggleCloakPayload(C2SToggleCloakPayload payload, Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || serverPlayer.isSpectator()) {
            return;
        }

        if (!(serverPlayer.getMainHandItem().getItem() instanceof com.predator.common.gameplay.item.CloakingDeviceItem)) {
            return;
        }

        PredatorCloakManager.toggle(serverPlayer);
    }
}
