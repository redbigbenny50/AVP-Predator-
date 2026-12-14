package com.predator;

import com.blib.api.BLibAPI;
import com.blib.api.common.mod.v1.BLibMod;
import com.predator.common.config.YautjaTierConfig;
import com.predator.common.data.fixer.migration.PredatorDataMigrations;
import com.predator.common.gameplay.cloak.PredatorCloakManager;
import com.predator.common.gameplay.explosion.plasma.PlasmaDetonation;
import com.predator.common.gameplay.gauntlet.destruct.GauntletDestructRegistry;
import com.predator.common.gameplay.net.PredatorNet;
import com.predator.common.gameplay.whip.WhipItem;
import com.predator.common.network.PredatorPacketDirectionRegistry;
import com.predator.common.network.PredatorServerPacketHandlerRegistry;
import com.predator.common.property.PredatorPropertyAccess;
import com.predator.common.registry.init.PredatorArmorMaterials;
import com.predator.common.registry.init.PredatorBlockEntityTypes;
import com.predator.common.registry.init.PredatorBlocks;
import com.predator.common.registry.init.PredatorCommands;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.PredatorEntitySpawns;
import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.PredatorGameRules;
import com.predator.common.registry.init.PredatorMenuTypes;
import com.predator.common.registry.init.PredatorMobEffects;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.creative_mode_tab.PredatorCreativeModeTabs;
import com.predator.common.registry.init.item.PredatorArmorItems;
import com.predator.common.registry.init.item.PredatorBlockItems;
import com.predator.common.registry.init.item.PredatorItems;
import com.predator.common.registry.init.item.block.PredatorSpawnEggItems;
import com.predator.mixin.ParrotSoundMapAccessor;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Predator {

    public static final String MOD_ID = "avp_predator";

    public static final BLibMod MOD = BLibAPI.createMod(MOD_ID);

    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static void initialize() {
        LOGGER.info("Initializing AVP (Predator) for mod loader '{}'", BLibAPI.getModLoaderType());

        PredatorPropertyAccess.INSTANCE.save();

        MOD.initialize(Predator::runInitialization);
    }

    private static void runInitialization() {
        // Load PredatorGameRules now: game rules must be registered before a world builds its GameRules, or the
        // rule silently does not exist in that world.
        PredatorGameRules.touch();

        // Before any yautja can spawn: attributes are read at spawn time.
        YautjaTierConfig.load();

        // Yautja honor: what each advancement is worth and the unlock threshold for being hunted.
        com.predator.common.config.YautjaHonorConfig.load();

        // The settings screen (/avp predator settings).
        com.predator.common.settings.PredatorSettings.register();

        // The water-cauldron wash for dyed furniture: at common setup, on both sides, once the items exist. From the
        // server's data reload alone, a client on a dedicated server never had it and mispredicted a placement.
        MOD.events().onCommonSetup().register(com.predator.common.gameplay.wright.piece.DyeablePieces::registerWashing);

        // A fighting arena is locked against the block changes no player event sees: acid, digging mobs, gunfire,
        // sprayed vapor and fire from any of the AVP mods.
        com.blib.api.common.block.v1.BlockChangeLocks.register(com.predator.common.gameplay.arena.ArenaManager::locked);

        // The yautja capture and freeze rules, shared through BLib with every capture tool and freeze source.
        com.predator.common.gameplay.capture.PredatorCaptureRules.register();

        // The cloak hides a concealed wearer from BLib's faction perception, except from observers it does not
        // work on (xenomorphs, the warden).
        com.blib.api.common.perception.v1.BLibPerception.register(
            (observer, player) -> !com.predator.common.gameplay.cloak.PredatorCloak.isConcealed(player)
                || com.predator.common.gameplay.cloak.PredatorCloak.isImmune(observer)
        );

        PredatorArmorItems.initialize();
        PredatorArmorMaterials.initialize();
        PredatorBlockEntityTypes.initialize();
        PredatorBlockItems.initialize();
        // The dye liquids. Their holders must exist before the blocks that wrap them are built.
        com.predator.common.gameplay.dye.DyeFluids.initialize();
        PredatorBlocks.initialize();
        PredatorCommands.initialize();
        PredatorCreativeModeTabs.initialize();
        PredatorDataComponents.initialize();
        PredatorEntitySpawns.initialize();
        PredatorEntityTypes.initialize();
        PredatorMenuTypes.initialize();
        PredatorItems.initialize();
        com.predator.common.gameplay.dye.DyeItems.initialize();
        PredatorMobEffects.initialize();
        // The mud bucket recipe that keeps its bucket in the result.
        com.predator.common.registry.init.PredatorRecipeSerializers.initialize();
        PredatorSoundEvents.initialize();
        PredatorSpawnEggItems.initialize();

        PredatorPacketDirectionRegistry.initialize();
        PredatorServerPacketHandlerRegistry.initialize();

        PredatorDataMigrations.initialize();
        com.predator.common.data.PredatorReloadListeners.initialize();

        // Cloak: the per-tick sweep checks the wearer still carries a device; the tracking hook sends the current state
        // to a player who walks into range of an already-cloaked predator.
        MOD.events().preLevelTick().register(PredatorCloakManager::tickLevel);
        MOD.events().onPlayerStartTrackingEntity().register(PredatorCloakManager::onStartTracking);
        // Caster charge poses and shoulder-caster lasers: a watcher coming back into range gets the current state, not
        // whatever it last saw before it left.
        MOD.events()
            .onPlayerStartTrackingEntity()
            .register(com.predator.common.gameplay.item.HandCasterItem::onStartTracking);
        MOD.events()
            .onPlayerStartTrackingEntity()
            .register(com.predator.common.gameplay.item.gauntlet.ShoulderCaster::onStartTracking);

        // Net: the sweep ages every net and frees expired ones; the tracking hook (registered below) shows the overlay
        // to a player who walks into view of an already-netted mob.
        MOD.events().preLevelTick().register(PredatorNet::tickLevel);

        // Gauntlet self-destruct: the deadline backstop, and interrupted blasts picked back up after a restart.
        MOD.events().postLevelTick().register(GauntletDestructRegistry::tickLevel);

        // The whip's reel. One map lookup per player per tick when nobody is grappling.
        MOD.events().postLevelTick().register(level -> {
            for (var player : level.players()) {
                WhipItem.tickPlayer(player);
            }
        });
        MOD.events().postLevelTick().register(PlasmaDetonation::resumeUnfinished);

        // Yautja honor: retroactive credit on login, and the WY Ape set check.
        MOD.events().postLevelTick().register(com.predator.common.gameplay.hunt.YautjaHonor::tickLevel);

        // The hunt: the Hunter's Moon and the attack.
        MOD.events().postLevelTick().register(com.predator.common.gameplay.hunt.HuntDirector::tickLevel);
        // Reputation messages of the same kind are added up into one line (ClanReputation.notice).
        MOD.events().postLevelTick().register(com.predator.common.gameplay.clan.ClanReputation::tickLevel);

        // The Youngblood Challenge event: the spawn roll (overworld) and every running challenge.
        MOD.events().postLevelTick().register(com.predator.common.gameplay.challenge.YoungbloodChallenge::tickLevel);

        // Arena fights: rounds, spawning and the border checks (only levels with a fight do any work); a fresh server
        // never has a fight running.
        MOD.events().postLevelTick().register(com.predator.common.gameplay.arena.ArenaFights::tickLevel);
        MOD.events().onServerStarted().register(com.predator.common.gameplay.arena.ArenaFights::onServerStarted);
        MOD.events().onServerStopping().register(com.predator.common.gameplay.arena.ArenaFights::onServerStopping);
        // Game-time maps that must not carry into the next single-player world.
        MOD.events().onServerStopped().register(server -> {
            com.predator.common.gameplay.net.PredatorNet.clear();
            com.predator.common.gameplay.whip.WhipGrapple.clear();
            com.predator.common.gameplay.item.gauntlet.ShoulderCaster.clear();
            com.predator.common.gameplay.explosion.plasma.PlasmaDetonation.clear();
            com.predator.common.gameplay.cloak.PredatorCloakManager.clear();
            com.predator.common.gameplay.cloak.PredatorCloakLostTrack.clear();
            com.predator.common.gameplay.entity.living.yautja.YautjaTaunts.clear();
            com.predator.common.gameplay.item.battleaxe.BattleaxeItem.clear();
            com.predator.common.gameplay.item.combistick.CombiStickDelayedStrike.clear();
            com.predator.common.gameplay.item.HandCasterItem.clear();
            com.predator.common.gameplay.arena.ArenaSetup.clear();
            // A debug switch; the next world in this session must not start with every yautja in test mode.
            com.predator.common.debug.PredatorCasterTestMode.setEnabled(false);
            com.predator.common.debug.PredatorPathDebug.clear();
            // Path diagnostics are a debug switch too; turning them off also empties their per-yautja state.
            com.predator.common.debug.PredatorPathDiagnostics.setEnabled(false);
            com.predator.common.gameplay.entity.living.yautja.YautjaThreatAssessment.clear();
            com.predator.common.gameplay.entity.living.worshipper.WorshipperTrades.clearTempleCache();
        });
        // A non-player cloak wearer that dies, is removed, unloads with its chunk or changes dimension leaves no
        // runtime
        // behind (servers ran up one per yautja). One that loads back in starts uncloaked and its cloak goal
        // re-engages.
        MOD.events().onEntityRemove().register((entity, reason) -> {
            if (
                !entity.level().isClientSide()
                    && !(entity instanceof net.minecraft.world.entity.player.Player)
            ) {
                com.predator.common.gameplay.cloak.PredatorCloakManager.forget(entity);
            }
        });
        // A player who logs out is never ticked again: end a net struggle (its boss bar holds the player) and drop the
        // per-player combat state, so nothing keeps the old player object or fires after a relog.
        MOD.events().onEntityRemove().register((entity, reason) -> {
            if (
                entity instanceof net.minecraft.server.level.ServerPlayer player
                    && reason == net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_WITH_PLAYER
            ) {
                com.predator.common.gameplay.net.NetStruggle.end(player);
                com.predator.common.gameplay.item.combistick.CombiStickDelayedStrike.forget(player);
                com.predator.common.gameplay.item.gauntlet.ShoulderCaster.forget(player);
                com.predator.common.gameplay.item.HandCasterItem.forget(player);
                // Path drawing is per watcher; a watcher who has left should not keep it running.
                com.predator.common.debug.PredatorPathDebug.toggle(player, false);
            }
        });
        MOD.events().onEntityLoad().register(com.predator.common.gameplay.arena.ArenaFights::onEntityLoad);
        // A weapon held on a yautja for 2-3 s turns it on the shooter. See YautjaAimSense.
        MOD.events().postLevelTick().register(com.predator.common.gameplay.entity.living.yautja.YautjaAimSense::tickLevel);
        MOD.events().onEntityLoad().register(com.predator.common.gameplay.entity.living.yautja.YautjaAimSense::onEntityLoad);
        // The freeze grenade's ice: thaws it back to what it was, and keeps whatever stands in it freezing.
        MOD.events().postLevelTick().register(com.predator.common.gameplay.hunt.FreezePatches::tickLevel);
        MOD.events().onServerStarted().register(PredatorGameRules::applySingleplayerDefault);
        // The predMaskHud game rule, sent to each player (game rules are not synced to clients on their own).
        MOD.events().postLevelTick().register(com.predator.common.gameplay.hud.MaskHudSync::tickLevel);
        // Every player is given the Hunter's Journal once.
        MOD.events().postLevelTick().register(com.predator.common.gameplay.journal.HuntersJournal::tickLevel);
        MOD.events().onPlayerStartTrackingEntity().register(PredatorNet::onStartTracking);
        // Veritanium Shackles: a newly seen bound mob is drawn bound.
        MOD.events().onPlayerStartTrackingEntity().register(com.predator.common.gameplay.shackle.Shackles::onStartTracking);

        // Hooked to the level tick because the parrot map must be filled after registries exist; the body runs once.
        MOD.events().preLevelTick().register(Predator::injectCustomParrotSounds);
    }

    // Makes parrots imitate the yautja click. Runs once per game.
    public static void injectCustomParrotSounds(Level level) {
        if (level.isClientSide || parrotSoundsInjected) {
            return;
        }

        // A parrot near a yautja imitates its click, at the parrot's own pitch.
        ParrotSoundMapAccessor.getSoundMap().put(PredatorEntityTypes.YAUTJA.get(), PredatorSoundEvents.YAUTJA_CLICK.get());
        parrotSoundsInjected = true;
    }

    /** Vanilla's parrot sound map is static, so it is filled once per game, not on every level tick. */
    private static boolean parrotSoundsInjected;
}
