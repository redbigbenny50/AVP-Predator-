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
        // ⚠⚠ FORCE-LOADS PredatorGameRules SO ITS STATIC INITIALISER RUNS NOW. Gamerules register into a static
        // table that vanilla reads when a GameRules instance is BUILT, i.e. when a world loads. If the class were
        // first touched by the cloak goal or a command, registration would happen after that and the rule would
        // simply not exist in the world — present in code, absent from /gamerule, silently doing nothing.
        PredatorGameRules.touch();

        // ⚠ BEFORE any yautja can spawn — attributes are read at spawn time, so a config loaded later would leave
        // every already-loaded predator on the old numbers until its chunk reloaded.
        YautjaTierConfig.load();

        // Yautja honor: what each advancement is worth and the unlock threshold for being hunted.
        com.predator.common.config.YautjaHonorConfig.load();

        // Nov 30 - the settings screen (/avp predator settings).
        com.predator.common.settings.PredatorSettings.register();

        // Nov 30 - the yautja capture and freeze rules, shared through BLib with every capture tool and freeze source.
        com.predator.common.gameplay.capture.PredatorCaptureRules.register();

        // ⚠ Aug 28 — the ONE cross-repo touch of the claim-HUD feature: the cloak plugs into BLib's perception
        // registry so faction awareness cannot see a concealed wearer — except observers the cloak simply does
        // not work on (xenomorphs, the warden — the cloak's own immune list), exactly his ruling: "if cloaked
        // they shouldnt notice you at all, except xenomorphs".
        com.blib.api.common.perception.v1.BLibPerception.register(
            (observer, player) -> !com.predator.common.gameplay.cloak.PredatorCloak.isConcealed(player)
                || com.predator.common.gameplay.cloak.PredatorCloak.isImmune(observer)
        );

        PredatorArmorItems.initialize();
        PredatorArmorMaterials.initialize();
        PredatorBlockEntityTypes.initialize();
        PredatorBlockItems.initialize();
        // Nov 7 - the dye liquids. ⚠ Their holders must exist before the blocks that wrap them are built.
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
        // Dec 3 - the mud bucket recipe that keeps its bucket in the result.
        com.predator.common.registry.init.PredatorRecipeSerializers.initialize();
        PredatorSoundEvents.initialize();
        PredatorSpawnEggItems.initialize();

        PredatorPacketDirectionRegistry.initialize();
        PredatorServerPacketHandlerRegistry.initialize();

        PredatorDataMigrations.initialize();
        com.predator.common.data.PredatorReloadListeners.initialize();

        // Cloak: the per-tick sweep re-derives engagement from "is a device still in the wearer's inventory", and
        // the tracking hook hands a newly-arrived observer the current state — without it, walking into range of an
        // already-cloaked predator would render them normally until the next state change, which may never come.
        MOD.events().preLevelTick().register(PredatorCloakManager::tickLevel);
        MOD.events().onPlayerStartTrackingEntity().register(PredatorCloakManager::onStartTracking);

        // Net: the sweep ages every net and frees what has run out; the tracking hook shows the overlay to someone
        // who walks into view of an already-netted mob, which otherwise would never be told.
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

        // The hunt: the Hunter's Moon, phase 1, and (pass 3) the attack. Overworld only.
        MOD.events().postLevelTick().register(com.predator.common.gameplay.hunt.HuntDirector::tickLevel);
        // Dec 6 - reputation messages of the same kind are added up into one line (ClanReputation.notice).
        MOD.events().postLevelTick().register(com.predator.common.gameplay.clan.ClanReputation::tickLevel);

        // Nov 23 - the Youngblood Challenge event: the spawn roll (overworld) and every running challenge.
        MOD.events().postLevelTick().register(com.predator.common.gameplay.challenge.YoungbloodChallenge::tickLevel);

        // Nov 8 - arena fights: rounds, spawning and the border checks (only levels with a fight do any work), and a
        // fresh server never has a fight running.
        MOD.events().postLevelTick().register(com.predator.common.gameplay.arena.ArenaFights::tickLevel);
        MOD.events().onServerStarted().register(com.predator.common.gameplay.arena.ArenaFights::onServerStarted);
        MOD.events().onServerStopping().register(com.predator.common.gameplay.arena.ArenaFights::onServerStopping);
        MOD.events().onEntityLoad().register(com.predator.common.gameplay.arena.ArenaFights::onEntityLoad);
        // Oct 16: a weapon held on a yautja for 2-3 s is felt - it turns on the shooter. See YautjaAimSense.
        MOD.events().postLevelTick().register(com.predator.common.gameplay.entity.living.yautja.YautjaAimSense::tickLevel);
        // The freeze grenade's ice: thaws it back to what it was, and keeps whatever stands in it freezing.
        MOD.events().postLevelTick().register(com.predator.common.gameplay.hunt.FreezePatches::tickLevel);
        MOD.events().onServerStarted().register(PredatorGameRules::applySingleplayerDefault);
        // Nov 21 - the predMaskHud game rule, sent to each player (game rules are not sent to clients on their own).
        MOD.events().postLevelTick().register(com.predator.common.gameplay.hud.MaskHudSync::tickLevel);
        // Nov 30 - every player is given the Hunter's Journal once.
        MOD.events().postLevelTick().register(com.predator.common.gameplay.journal.HuntersJournal::tickLevel);
        MOD.events().onPlayerStartTrackingEntity().register(PredatorNet::onStartTracking);
        // Nov 29 - Veritanium Shackles: a newly seen bound mob is drawn bound.
        MOD.events().onPlayerStartTrackingEntity().register(com.predator.common.gameplay.shackle.Shackles::onStartTracking);

        // Oct 14 - still hooked to the level tick (the parrot map must be filled after registries exist), but it now
        // runs
        // its body once - see injectCustomParrotSounds.
        MOD.events().preLevelTick().register(Predator::injectCustomParrotSounds);
    }

    // Marine Spawns and Ash placement in nuked zones
    public static void injectCustomParrotSounds(Level level) {
        if (level.isClientSide || parrotSoundsInjected) {
            return;
        }

        // Oct 14 - a parrot near a yautja now imitates the yautja's CLICK (it was the allay's placeholder sound). The
        // parrot plays it at its own pitch, so it reads as a parrot doing the click.
        ParrotSoundMapAccessor.getSoundMap().put(PredatorEntityTypes.YAUTJA.get(), PredatorSoundEvents.YAUTJA_CLICK.get());
        parrotSoundsInjected = true;
    }

    /**
     * The parrot map is vanilla's static table, filled once per game. ⚠ This used to run on EVERY level tick of every
     * dimension - a map write 20 times a second per dimension, for ever.
     */
    private static boolean parrotSoundsInjected;
}
