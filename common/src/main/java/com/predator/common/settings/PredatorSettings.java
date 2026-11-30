package com.predator.common.settings;

import com.blib.api.common.settings.v1.BLibSettings;
import com.blib.api.common.settings.v1.GameRuleSettings;
import com.blib.api.common.settings.v1.JsonFileSettings;
import com.blib.api.common.settings.v1.MobStats;
import com.blib.api.common.settings.v1.Setting;
import com.blib.api.common.settings.v1.SettingsModule;
import com.blib.api.common.settings.v1.SettingsSection;
import com.predator.common.config.YautjaHonorConfig;
import com.predator.common.config.YautjaTierConfig;
import com.predator.common.gameplay.entity.living.yautja.YautjaTier;
import com.predator.common.gameplay.workstation.bounty.BountyQuarry;
import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.PredatorGameRules;
import net.minecraft.world.entity.EntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Nov 30 - avp_predator's pages on the shared settings screen ({@code /avp predator settings}): game rules, honor,
 * hunter tiers (the yautja's own stats), bounties, hunts, worshippers and the worshippers' mob stats.
 * <p>
 * Honor and tiers are written straight into {@code avp_predator-honor.json} and {@code avp_predator-tiers.json} and the
 * mod reads them again at once. Tier stats are given to a yautja when it spawns, so a change reaches new spawns.
 * </p>
 */
public final class PredatorSettings {

    private static final JsonFileSettings HONOR = new JsonFileSettings(YautjaHonorConfig::configPath, YautjaHonorConfig::load);

    private static final JsonFileSettings TIERS = new JsonFileSettings(YautjaTierConfig::configPath, YautjaTierConfig::load);

    private static final String NEW_SPAWNS = "New spawns";

    private static final String[] RUNG_KEYS = { "youngblood", "blooded", "elite", "elder", "clan_leader" };

    private static final String[] RUNG_NAMES = { "Youngblood", "Blooded", "Elite", "Elder", "Clan Leader" };

    private PredatorSettings() {}

    public static void register() {
        BLibSettings.register(new SettingsModule("predator", "PREDATOR", 30, PredatorSettings::server, List::of));
        MobStats.register("predator", "avp_predator-mobstats.json", PredatorSettings::mobGroups);
    }

    private static List<SettingsSection> server() {
        return List.of(
            new SettingsSection("GAME RULES", gameRules()),
            new SettingsSection("HONOR", honor()),
            new SettingsSection("HUNTER TIERS", tiers()),
            new SettingsSection("BOUNTIES", bounties()),
            new SettingsSection("HUNTS", hunts()),
            new SettingsSection("WORSHIPPERS", worshippers()),
            MobStats.section("predator", "Mobs already in the world change at once. The yautja's own stats are on HUNTER TIERS.")
        );
    }

    private static List<Setting> gameRules() {
        return List.of(
            GameRuleSettings.bool(
                PredatorGameRules.PREDATOR_CLOAKING,
                "Predator Cloaking",
                "Yautja can cloak. Off: they never turn invisible, which helps when filming or checking animations. A player's own cloaking device still works."
            ),
            GameRuleSettings.bool(
                PredatorGameRules.PRED_NUKE,
                "Pred Nuke",
                "The gauntlet's self destruct works. Off: it can't be armed. On a dedicated server it starts off the first time a world runs; after that it stays as an op sets it."
            ),
            GameRuleSettings.bool(
                PredatorGameRules.DISABLE_YAUTJA_HUNTS,
                "Disable Hunts",
                "On: Hunters never come for players. Off: players worthy of being hunted get hunted."
            ),
            GameRuleSettings.bool(
                PredatorGameRules.DISABLE_YOUNGBLOOD_CHALLENGES,
                "No Youngblood Duels",
                "On: no new Youngblood Challenges appear. Off: they appear now and then in desert, badlands and savanna."
            ),
            GameRuleSettings.bool(
                PredatorGameRules.REP_NOTICE,
                "Rep Notices",
                "Shows clan reputation gains and losses in chat. Off hides them for every module."
            ),
            GameRuleSettings.bool(
                PredatorGameRules.PRED_MASK_HUD,
                "Mask HUD",
                "Draws the predator mask's frame on screen for players wearing the mask. F1 still hides it for one player."
            ),
            GameRuleSettings.bool(
                PredatorGameRules.ARENA_BOSSES,
                "Arena Bosses",
                "Bosses can be picked as arena opponents. Off: only normal mobs can be picked."
            ),
            GameRuleSettings.bool(
                PredatorGameRules.GUN_BALANCING,
                "Gun Balancing",
                "Gunfire from other gun mods (TACZ, Point Blank) is balanced against this suite's own guns. Off: those guns do their full damage. The same rule as on the Alien page."
            ),
            GameRuleSettings.bool(
                PredatorGameRules.YAUTJA_DEBUG_INVENTORY,
                "Debug Inventory",
                "A creative player can open a yautja's inventory by right clicking it with an empty hand, to check how it holds a weapon. For testing only."
            )
        );
    }

    private static List<Setting> honor() {
        return List.of(
            HONOR.integer("unlock", "Huntable At", "unlock_threshold", YautjaHonorConfig.DEFAULT_UNLOCK_THRESHOLD)
                .range(0, 100000)
                .step(10)
                .describe(
                    "The honor at which a player becomes worthy of being hunted. Losing a hunt never takes a player below this, so once huntable, always huntable."
                ),
            HONOR.map("advancements", "Advancements", "advancements", YautjaHonorConfig::defaultAdvancements)
                .title("ADVANCEMENTS")
                .entries(
                    "ADVANCEMENT:",
                    "Honor the first time a player earns this advancement. The list replaces the built-in one, so a removed entry pays nothing.",
                    "Type the advancement id, like minecraft:story/mine_stone"
                )
                .describe(
                    "Honor a player earns the first time they get each advancement. The list replaces the built-in one, so a removed entry pays nothing. Advancements from mods that are not installed are never earned, so they pay nothing either."
                )
        );
    }

    private static List<Setting> tiers() {
        var rows = new ArrayList<Setting>();
        rows.add(
            TIERS.decimal("champion", "Champion Bonus", "champion_bonus", YautjaTierConfig.DEFAULT_CHAMPION_BONUS)
                .range(0, 5)
                .step(0.05)
                .effect(NEW_SPAWNS)
                .describe("Extra a Champion (the Wolf, and later ones) gets on top of its tier, as a fraction. 0.15 is 15% more.")
        );

        for (var tier : YautjaTier.values()) {
            var d = tier.defaults();
            var name = tierName(tier);
            var at = tier.serializedName() + ".";
            var children = List.of(
                stat(
                    tier,
                    TIERS.decimal("health", "Health", at + "health", d.health()).range(1, 10000).step(5),
                    "How much damage it takes to kill. A player has 20."
                ),
                stat(
                    tier,
                    TIERS.decimal("armor", "Armor", at + "armor", d.armor()).range(0, 30).step(1),
                    "Armor points. Minecraft caps armor at 30."
                ),
                stat(
                    tier,
                    TIERS.decimal("toughness", "Toughness", at + "toughness", d.toughness()).range(0, 20).step(1),
                    "How well its armor holds against big hits. It falls as the tier rises on purpose, so better weapons show against the top ranks."
                ),
                stat(
                    tier,
                    TIERS.decimal("damage", "Damage", at + "damage", d.damage()).range(0, 1000).step(0.5),
                    "Damage from its melee weapons, before armor."
                ),
                stat(
                    tier,
                    TIERS.decimal("knockback", "Knockback Resist", at + "knockback_resistance", d.knockbackResistance())
                        .range(0, 1)
                        .step(0.05),
                    "How much it ignores knockback. 1 is none at all."
                ),
                stat(
                    tier,
                    TIERS.decimal("caster", "Caster Damage", at + "caster_damage", d.casterDamage()).range(0, 1000).step(0.5),
                    "Damage of one plasma caster bolt."
                ),
                stat(
                    tier,
                    TIERS.decimal("thrown", "Thrown Damage", at + "thrown_damage", d.thrownDamage()).range(0, 10).step(0.05),
                    "Multiplies the damage of everything it throws: combi stick, shuriken, smart disc. 1 is normal."
                ),
                stat(
                    tier,
                    TIERS.decimal("tech", "Tech Damage", at + "tech_damage", d.techDamage()).range(0, 10).step(0.05),
                    "Multiplies the damage of its devices: wrist dart, fire pellet. 1 is normal. The caster has its own number."
                ),
                stat(
                    tier,
                    TIERS.decimal("deflect", "Deflect Chance", at + "deflect_chance", d.deflectChance()).range(0, 1).step(0.01),
                    "Chance to deflect an arrow or bolt, from 0 to 1. 0.1 is 1 in 10."
                ),
                stat(
                    tier,
                    TIERS.decimal("hunter_stats", "Hunter Stat Bonus", at + "hunter_stat_bonus", d.hunterStatBonus())
                        .range(0, 5)
                        .step(0.01),
                    "Extra damage, armor and toughness a Hunter of this rank gets, as a fraction. Lower ranks get more on purpose."
                ),
                stat(
                    tier,
                    TIERS.decimal("hunter_health", "Hunter Health Bonus", at + "hunter_health_bonus", d.hunterHealthBonus())
                        .range(0, 5)
                        .step(0.01),
                    "Extra health a Hunter of this rank gets, as a fraction."
                )
            );
            rows.add(
                Setting.group(tier.serializedName(), name, children)
                    .describe(
                        "Every stat of a " + name
                            + " yautja. What spawns naturally, from a spawn egg and from /summon is Blooded; the others come with hunts and events."
                    )
            );
        }

        return rows;
    }

    private static Setting stat(YautjaTier tier, Setting setting, String text) {
        return setting.effect(NEW_SPAWNS)
            .title(tierName(tier).toUpperCase(Locale.ROOT) + " " + setting.name().toUpperCase(Locale.ROOT))
            .describe(text + " Yautja get their stats when they spawn, so ones already in the world keep theirs.");
    }

    private static String tierName(YautjaTier tier) {
        var out = new StringBuilder();

        for (var word : tier.serializedName().split("_")) {
            out.append(out.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }

        return out.toString();
    }

    private static List<Setting> bounties() {
        var rows = new ArrayList<Setting>();
        rows.add(
            HONOR.integer("daily", "Daily Limit", "bounties.daily_limit", YautjaHonorConfig.DEFAULT_BOUNTY_DAILY_LIMIT)
                .range(0, 1000)
                .describe("How many bounties one player may take from the Tracker Table per in-game day. 0 means no limit.")
        );

        for (var quarry : BountyQuarry.values()) {
            var id = quarry.name().toLowerCase(Locale.ROOT);
            // label(2) reads "2 ZOMBIES"; the row shows the plural only.
            var plural = quarry.label(2);
            var name = titleCase(plural.substring(plural.indexOf(' ') + 1));
            rows.add(
                HONOR.integer(id, name, "bounties.honor." + id, quarry.defaultHonor())
                    .range(0, 30000)
                    .step(5)
                    .title(name.toUpperCase(Locale.ROOT) + " BOUNTY")
                    .describe(
                        "Honor a finished bounty on " + name.toLowerCase(Locale.ROOT)
                            + " pays. A Bounty Map keeps the honor written on it when it was taken."
                    )
            );
        }

        return rows;
    }

    private static List<Setting> hunts() {
        var rows = new ArrayList<Setting>();

        for (var rung = 0; rung < RUNG_KEYS.length; rung++) {
            rows.add(
                HONOR.integer(
                    "kill_" + RUNG_KEYS[rung],
                    "Kill " + RUNG_NAMES[rung],
                    "hunters.kill_honor." + RUNG_KEYS[rung],
                    YautjaHonorConfig.defaultKillHonor(rung)
                )
                    .range(0, 30000)
                    .step(25)
                    .describe("Honor for killing a " + RUNG_NAMES[rung] + " Hunter. A Hunter's rank follows the player's Jungle Clan rank.")
            );
        }

        rows.add(
            HONOR.integer("loss", "Hunt Loss", "hunters.loss_honor", YautjaHonorConfig.DEFAULT_LOSS_HONOR)
                .range(0, 1000)
                .step(10)
                .describe(
                    "Honor a player loses when their own Hunter kills them. It never takes them below the Huntable At value on the HONOR page."
                )
        );
        rows.add(
            HONOR.integer("challenge_chance", "Challenge Chance", "challenge.chance_per_day", YautjaHonorConfig.DEFAULT_CHALLENGE_CHANCE)
                .range(0, 10000)
                .info("UNIT:", "1 in this many, per player per day")
                .describe(
                    "Each player's chance per in-game day that a Youngblood Challenge appears near them, as one in this many. They appear in desert, badlands and savanna, never jungle. 0 turns them off."
                )
        );
        rows.add(
            HONOR.integer("honorable", "Honorable Bonus", "challenge.honorable_bonus", YautjaHonorConfig.DEFAULT_CHALLENGE_HONORABLE_BONUS)
                .range(0, 30000)
                .step(25)
                .describe("Honor for beating all three Youngbloods one at a time, on top of the advancement's own honor.")
        );
        rows.add(
            HONOR.integer("group", "Group Bonus", "challenge.group_bonus", YautjaHonorConfig.DEFAULT_CHALLENGE_GROUP_BONUS)
                .range(0, 30000)
                .step(25)
                .describe("Honor for beating all three Youngbloods at once, on top of the advancement's own honor.")
        );
        return rows;
    }

    private static List<Setting> worshippers() {
        var rows = new ArrayList<Setting>();
        rows.add(
            HONOR.integer("trades", "Trades Per Honor", "worshippers.trades_per_honor", YautjaHonorConfig.DEFAULT_TRADES_PER_HONOR)
                .range(0, 1000)
                .describe("One honor for every this many trades with worshippers. 0 turns trade honor off.")
        );
        var levels = new String[] { "Apprentice", "Journeyman", "Expert", "Master" };

        for (var i = 0; i < levels.length; i++) {
            rows.add(
                HONOR.integer(
                    "level_" + (i + 2),
                    levels[i] + " Honor",
                    "worshippers.level_up_honor[" + i + "]",
                    YautjaHonorConfig.defaultLevelHonor(i + 2)
                )
                    .range(0, 1000)
                    .describe(
                        "Honor paid once when a player's trading takes a worshipper up to " + levels[i].toLowerCase(Locale.ROOT) + "."
                    )
            );
        }

        return rows;
    }

    private static List<MobStats.Group> mobGroups() {
        return List.of(
            new MobStats.Group("worshipper", "Worshipper", () -> List.<EntityType<?>>of(PredatorEntityTypes.WORSHIPPER.get())),
            new MobStats.Group(
                "worshipper_warrior",
                "Worshipper Warrior",
                () -> List.<EntityType<?>>of(PredatorEntityTypes.WORSHIPPER_WARRIOR.get())
            )
        );
    }

    private static String titleCase(String text) {
        var out = new StringBuilder();

        for (var word : text.toLowerCase(Locale.ROOT).split(" ")) {
            if (!word.isEmpty()) {
                out.append(out.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }

        return out.toString();
    }
}
