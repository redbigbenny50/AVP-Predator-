package com.predator.common.registry.init;

import com.predator.common.gameplay.gauntlet.destruct.GauntletDestructRegistry;
import com.predator.mixin.MixinGameRulesAccessor;
import com.predator.mixin.MixinGameRulesBooleanValueAccessor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

/**
 * Game rules this mod adds: per world, kept across restarts, and changeable by an operator mid-session. Registered
 * through this mod's own GameRules accessor mixins since {@code GameRules.register} is private. Registration happens in
 * the static initialiser, so the class must be loaded during setup ({@link #touch}). Game rules are not synced to
 * clients on their own; client-side rules need their own packet.
 */
public final class PredatorGameRules {

    /**
     * Whether yautja cloak at all. Default true; off is a testing and filming aid. Applies to the mob only, not a
     * player's cloaking device.
     */
    public static final GameRules.Key<GameRules.BooleanValue> PREDATOR_CLOAKING = MixinGameRulesAccessor
        .avp_predator$register(
            "predatorCloaking",
            GameRules.Category.MOBS,
            MixinGameRulesBooleanValueAccessor.avp_predator$create(true)
        );

    /**
     * {@code prednuke}: the gauntlet self-destruct system. The static default is true (single player); on a dedicated
     * server {@link #applySingleplayerDefault} forces it off the first time each world starts (recorded in the destruct
     * registry's saved data), so an op's {@code /gamerule prednuke true} then sticks.
     */
    public static final GameRules.Key<GameRules.BooleanValue> PRED_NUKE = MixinGameRulesAccessor
        .avp_predator$register(
            "prednuke",
            GameRules.Category.MISC,
            MixinGameRulesBooleanValueAccessor.avp_predator$create(true)
        );

    /**
     * Lets a creative player open a yautja's inventory by right-clicking it empty-handed: a development tool for
     * checking how a yautja holds and swings a weapon. Default off.
     */
    public static final GameRules.Key<GameRules.BooleanValue> YAUTJA_DEBUG_INVENTORY = MixinGameRulesAccessor
        .avp_predator$register(
            "yautjaDebugInventory",
            GameRules.Category.MISC,
            MixinGameRulesBooleanValueAccessor.avp_predator$create(false)
        );

    /**
     * When on, no Hunter's Moon begins and every running hunt ends on the next tick (HuntDirector.tickLevel). Honor
     * keeps accruing. Default off.
     */
    public static final GameRules.Key<GameRules.BooleanValue> DISABLE_YAUTJA_HUNTS = MixinGameRulesAccessor
        .avp_predator$register(
            "disableYautjaHunts",
            GameRules.Category.MOBS,
            MixinGameRulesBooleanValueAccessor.avp_predator$create(false)
        );

    /** Turns the Youngblood Challenge event off (no new challenges appear). Default off. */
    public static final GameRules.Key<GameRules.BooleanValue> DISABLE_YOUNGBLOOD_CHALLENGES = MixinGameRulesAccessor
        .avp_predator$register(
            "disableYoungbloodChallenges",
            GameRules.Category.MOBS,
            MixinGameRulesBooleanValueAccessor.avp_predator$create(false)
        );

    /**
     * {@code gunBalancing}: whether TACZ and Point Blank gunfire is balanced against this suite's guns (see
     * GunDamageParity). Default on; avp_human's guns are never touched. Shared with avp_alien, which registers the same
     * id: whichever mod loads first registers it and the other reuses the key ({@link #sharedBoolean}).
     */
    public static final GameRules.Key<GameRules.BooleanValue> GUN_BALANCING = sharedBoolean("gunBalancing", GameRules.Category.MOBS, true);

    /**
     * {@code repnotice}: clan reputation messages in chat (only avp_predator sends reputation chat). Default on. Shared
     * by id, like gunBalancing, so a sibling mod could reuse it. BLib's faction hub names it in its footer only when it
     * is registered.
     */
    public static final GameRules.Key<GameRules.BooleanValue> REP_NOTICE = sharedBoolean("repnotice", GameRules.Category.CHAT, true);

    /**
     * {@code predMaskHud}: whether the predator mask's HUD frame is drawn (MaskHud), for the whole world. Default on.
     * The HUD is client-side, so MaskHudSync sends the rule to each player.
     */
    public static final GameRules.Key<GameRules.BooleanValue> PRED_MASK_HUD = MixinGameRulesAccessor
        .avp_predator$register(
            "predMaskHud",
            GameRules.Category.PLAYER,
            MixinGameRulesBooleanValueAccessor.avp_predator$create(true)
        );

    /**
     * {@return the boolean rule {@code id}} The one a sibling mod already registered, or a new one. Locked on
     * {@code GameRules.class}, the monitor avp_alien also locks, so look-up and registration are one step.
     */
    private static GameRules.Key<GameRules.BooleanValue> sharedBoolean(String id, GameRules.Category category, boolean defaultValue) {
        synchronized (GameRules.class) {
            @SuppressWarnings("unchecked")
            GameRules.Key<GameRules.BooleanValue>[] found = new GameRules.Key[1];

            GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {

                @Override
                public void visitBoolean(GameRules.Key<GameRules.BooleanValue> key, GameRules.Type<GameRules.BooleanValue> type) {
                    if (key.getId().equals(id)) {
                        found[0] = key;
                    }
                }
            });

            if (found[0] != null) {
                return found[0];
            }

            return MixinGameRulesAccessor.avp_predator$register(
                id,
                category,
                MixinGameRulesBooleanValueAccessor.avp_predator$create(defaultValue)
            );
        }
    }

    public static boolean areYoungbloodChallengesDisabled(Level level) {
        return level.getGameRules().getBoolean(DISABLE_YOUNGBLOOD_CHALLENGES);
    }

    /** {@return whether the hunts are switched off by the {@code disableYautjaHunts} game rule} */
    public static boolean areYautjaHuntsDisabled(Level level) {
        return level.getGameRules().getBoolean(DISABLE_YAUTJA_HUNTS);
    }

    public static boolean isYautjaDebugInventoryEnabled(Level level) {
        return level.getGameRules().getBoolean(YAUTJA_DEBUG_INVENTORY);
    }

    public static boolean isSelfDestructEnabled(Level level) {
        return level.getGameRules().getBoolean(PRED_NUKE);
    }

    /** Registered on {@code onServerStarted}; see {@link #PRED_NUKE}. */
    public static void applySingleplayerDefault(MinecraftServer server) {
        if (server.isDedicatedServer() && GauntletDestructRegistry.get(server).markPrednukeDefaulted()) {
            server.getGameRules().getRule(PRED_NUKE).set(false, server);
        }
    }

    /**
     * Loads this class, which runs the registration above. Called from {@code Predator.runInitialization}: loaded any
     * later, the rules would be missing from worlds already built.
     */
    public static void touch() {
        // Intentionally empty.
    }

    private PredatorGameRules() {
        throw new UnsupportedOperationException();
    }

    /** {@code arenaBosses}: whether bosses can be picked as arena opponents. Default off. */
    public static final GameRules.Key<GameRules.BooleanValue> ARENA_BOSSES = MixinGameRulesAccessor
        .avp_predator$register(
            "arenaBosses",
            GameRules.Category.MOBS,
            MixinGameRulesBooleanValueAccessor.avp_predator$create(false)
        );
}
