package com.predator.common.config;

import com.blib.api.BLibAPI;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.predator.Predator;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Yautja honor: what each advancement is worth, and how much honor makes a player worthy of being hunted.
 * {@code config/avp_predator-honor.json}, same shape and behaviour as {@code avp_predator-tiers.json}.
 * <h2>His rulings (Oct 3-4)</h2>
 * <ul>
 * <li>Advancements across vanilla, avp_alien, avp_human and avp_predator give honor — gear at the low end, bosses at
 * the top, nothing above 50.</li>
 * <li>No single advancement unlocks a hunt; honor accumulates to {@link #unlockThreshold()} (150).</li>
 * <li>Honor is a currency for the planned faction work, so it is kept even after the unlock.</li>
 * </ul>
 * <h2>Cross-mod entries are just ids</h2> An avp_alien or avp_human id is a string. When that mod is not installed the
 * advancement does not exist, nothing can award it, and the entry simply never pays out — no class reference, no load
 * error.
 * <h2>⚠ The file REPLACES the list</h2> Unlike the tier config, which overrides field by field, an {@code advancements}
 * block in the file is the whole list, so a pack can REMOVE entries as well as add or retune them. Leave the block out
 * to keep the built-in list. A malformed file falls back to the defaults and never stops the game loading.
 */
public final class YautjaHonorConfig {

    private static final String FILE_NAME = "avp_predator-honor.json";

    private static final String CONFIG_DIR = "config";

    /** [stated] "this seems like a good total". */
    public static final int DEFAULT_UNLOCK_THRESHOLD = 150;

    private static final Map<String, Integer> DEFAULTS = buildDefaults();

    private static Map<String, Integer> values = DEFAULTS;

    private static int unlockThreshold = DEFAULT_UNLOCK_THRESHOLD;

    // ---------------------------------------------------------------- Hunters (the "hunters" block)
    // Nov 29 - [stated] the old honor ladder "will go and anything else tied to it will follow rep instead": the
    // Hunter's tier now comes from the Jungle Clan rank (HunterLadder.rollByRank). The ladder's tier_unlock_honor and
    // ladder_step are gone; a file that still has them has them taken out (see stripLadder).

    /**
     * Honor for killing a Hunter, by its tier, Youngblood..Clan Leader.
     * <p>
     * Nov 29 - [stated] "raise hunter kills to what you think they should be i think they go up by tier". They were 20
     * / 25 / 30 / 40 / 50, far below an arena fight (240 to 720) for the hardest fight in the mod, which also comes
     * only once every 8 days. No longer capped at 50.
     */
    private static final int[] DEFAULT_KILL_HONOR = { 200, 350, 500, 750, 1000 };

    /** What the defaults were before Nov 29; a config still holding exactly these is moved to the new ones, once. */
    private static final int[] OLD_KILL_HONOR = { 20, 25, 30, 40, 50 };

    private static final String KILL_HONOR_MIGRATED = "_kill_honor_nov29";

    private static final int MAX_KILL_HONOR = 30000;

    private static final String[] LADDER_NAMES = { "youngblood", "blooded", "elite", "elder", "clan_leader" };

    private static int[] killHonor = DEFAULT_KILL_HONOR.clone();

    /**
     * Oct 16 - [stated] "dieing to a hunter to make you lose 50 honor". The {@code loss_honor} entry of the hunters
     * block. Never takes a player below {@link #unlockThreshold()} - see {@link #honorAfterLoss(int)}.
     */
    public static final int DEFAULT_LOSS_HONOR = 200;

    /**
     * Nov 29 - [stated] the loss should go up now that a Hunter kill pays 200 to 1,000 (he answered "yes"; 200 is my
     * number). It was 50. A config still holding exactly 50 is moved to the new default, once, with the kill honor.
     */
    private static final int OLD_LOSS_HONOR = 50;

    private static int lossHonor = DEFAULT_LOSS_HONOR;

    /** {@return the honor for killing a Hunter on ladder rung {@code rung}} */
    /** {@return the honor a player loses when their own Hunter kills them} */
    public static int lossHonor() {
        return lossHonor;
    }

    /**
     * {@return a player's honor after losing a hunt}
     * <p>
     * Oct 16 - [stated] "we also want honor to stay locked at a minimum of 150 so they never lose the ability to get
     * hunted". The floor IS the unlock threshold (150 unless the config says otherwise), so a server that moves the
     * threshold moves the floor with it. ⚠ A player somehow already below it (a hunt forced by the debug command) is
     * never pushed below where they were, and never raised either.
     */
    public static int honorAfterLoss(int honor) {
        return Math.max(honor - lossHonor, Math.min(honor, unlockThreshold));
    }

    public static int killHonor(int rung) {
        return killHonor[rung];
    }

    // Nov 30 - read by the settings screen (/avp predator settings) for its defaults.

    /**
     * {@return the built-in honor for killing a Hunter on ladder rung {@code rung}, Youngblood (0) to Clan Leader (4)}
     */
    public static int defaultKillHonor(int rung) {
        return DEFAULT_KILL_HONOR[rung];
    }

    /** {@return the built-in honor for trading a worshipper up to {@code level}, 2 (apprentice) to 5 (master)} */
    public static int defaultLevelHonor(int level) {
        return DEFAULT_LEVEL_HONOR[level];
    }

    /** {@return the built-in advancement list} */
    public static Map<String, Integer> defaultAdvancements() {
        return Collections.unmodifiableMap(DEFAULTS);
    }

    /** {@return the config file} */
    public static Path configPath() {
        return path();
    }

    private YautjaHonorConfig() {
        throw new UnsupportedOperationException();
    }

    /** {@return the honor an advancement is worth, or 0 if it is not on the list} */
    public static int honorFor(ResourceLocation advancement) {
        return values.getOrDefault(advancement.toString(), 0);
    }

    /** {@return every advancement on the list and its worth, in file order} */
    public static Map<String, Integer> all() {
        return Collections.unmodifiableMap(values);
    }

    // ---------------------------------------------------------------- Nov 8: the worshippers
    // [stated] "leveling up a villager profession grants honor as do trades all be it slowly".

    public static final int DEFAULT_TRADES_PER_HONOR = 16;

    /** Honor for reaching each level, indexed by level (2 apprentice ... 5 master); 0 and 1 unused. */
    private static final int[] DEFAULT_LEVEL_HONOR = { 0, 0, 1, 1, 2, 3 };

    private static int tradesPerHonor = DEFAULT_TRADES_PER_HONOR;

    private static int[] levelHonor = DEFAULT_LEVEL_HONOR.clone();

    /** One honor every this many worshipper trades; 0 turns trade honor off. */
    public static int worshipperTradesPerHonor() {
        return tradesPerHonor;
    }

    /** Honor paid once when a player's trading takes a worshipper to {@code level} (2-5). */
    public static int worshipperLevelHonor(int level) {
        return level >= 0 && level < levelHonor.length ? levelHonor[level] : 0;
    }

    private static JsonObject worshippersJson() {
        var json = new JsonObject();
        json.addProperty(
            "_comment",
            "Honor from the worshipper villagers. trades_per_honor: one honor every N trades (0 = off). "
                + "level_up_honor: paid once when your trading levels a worshipper to apprentice, journeyman, expert, master."
        );
        json.addProperty("trades_per_honor", DEFAULT_TRADES_PER_HONOR);
        var levels = new com.google.gson.JsonArray();
        for (var i = 2; i <= 5; i++) {
            levels.add(DEFAULT_LEVEL_HONOR[i]);
        }
        json.add("level_up_honor", levels);
        return json;
    }

    private static void readWorshippers(JsonObject json) {
        if (json.has("trades_per_honor")) {
            tradesPerHonor = Math.max(0, json.get("trades_per_honor").getAsInt());
        }
        if (json.has("level_up_honor")) {
            var array = json.getAsJsonArray("level_up_honor");
            var read = DEFAULT_LEVEL_HONOR.clone();
            for (var i = 0; i < Math.min(4, array.size()); i++) {
                read[i + 2] = Math.max(0, array.get(i).getAsInt());
            }
            levelHonor = read;
        }
    }

    /** {@return the honor at which a player becomes worthy of being hunted} */
    public static int unlockThreshold() {
        return unlockThreshold;
    }

    private static Map<String, Integer> buildDefaults() {
        var defaults = new LinkedHashMap<String, Integer>();
        // 5
        put(defaults, "minecraft:adventure/kill_a_mob", 5);
        put(defaults, "minecraft:adventure/avoid_vibration", 5);
        put(defaults, "minecraft:nether/obtain_blaze_rod", 5);
        put(defaults, "minecraft:nether/summon_wither", 5);
        put(defaults, "minecraft:end/respawn_dragon", 5);
        put(defaults, "avp_alien:aliens/kill_an_alien", 5);
        put(defaults, "avp_alien:aliens/block_spitter_spit_with_head_shield", 5);
        put(defaults, "avp_human:humans/has_gun", 5);
        put(defaults, "avp_predator:hunt/live_fire", 5);
        // 10
        put(defaults, "minecraft:story/shiny_gear", 10);
        put(defaults, "minecraft:adventure/voluntary_exile", 10);
        put(defaults, "minecraft:end/elytra", 10);
        put(defaults, "minecraft:nether/get_wither_skull", 10);
        put(defaults, "minecraft:adventure/totem_of_undying", 10);
        put(defaults, "avp_alien:aliens/chitin_armor", 10);
        put(defaults, "avp_alien:aliens/remove_embryo_with_chorus_fruit", 10);
        put(defaults, "avp_human:humans/hire_marine", 10);
        // 15
        put(defaults, "minecraft:nether/netherite_armor", 15);
        put(defaults, "avp_alien:aliens/plated_chitin_armor", 15);
        put(defaults, "avp_alien:aliens/kill_all_normal_aliens", 15);
        put(defaults, "avp_alien:aliens/kill_all_irradiated_aliens", 15);
        put(defaults, "avp_alien:aliens/kill_all_nether_aliens", 15);
        put(defaults, "avp_alien:aliens/kill_all_aberrant_aliens", 15);
        put(defaults, "avp_predator:hunt/wy_ape_set", 15);
        // 20
        put(defaults, "minecraft:adventure/sniper_duel", 20);
        put(defaults, "minecraft:adventure/arbalistic", 20);
        put(defaults, "minecraft:adventure/two_birds_one_arrow", 20);
        put(defaults, "minecraft:adventure/blowback", 20);
        put(defaults, "minecraft:nether/return_to_sender", 20);
        put(defaults, "minecraft:nether/loot_bastion", 20);
        put(defaults, "minecraft:adventure/overoverkill", 20);
        put(defaults, "avp_alien:aliens/withstand_attack_party", 20);
        put(defaults, "avp_alien:aliens/kill_a_royal_alien", 20);
        // 35
        put(defaults, "minecraft:adventure/hero_of_the_village", 35);
        put(defaults, "minecraft:adventure/revaulting", 35);
        put(defaults, "minecraft:nether/uneasy_alliance", 35);
        put(defaults, "minecraft:adventure/kill_all_mobs", 35);
        put(defaults, "avp_alien:aliens/defeat_a_raid", 35);
        put(defaults, "avp_alien:aliens/dual_variant_raids", 35);
        put(defaults, "avp_alien:aliens/lead_raid_to_enemy_hive", 35);
        put(defaults, "avp_alien:aliens/kill_a_harbinger", 35);
        put(defaults, "avp_alien:aliens/kill_a_hive", 35);
        put(defaults, "avp_predator:hunt/blooded", 35);
        put(defaults, "avp_predator:hunt/kill_elder_guardian", 35);
        // 50
        put(defaults, "minecraft:end/kill_dragon", 50);
        put(defaults, "avp_alien:aliens/kill_an_empress", 50);
        put(defaults, "avp_alien:aliens/kill_a_lineage", 50);
        put(defaults, "avp_alien:aliens/broken_throne", 50);
        put(defaults, "avp_alien:aliens/kill_all_aliens", 50);
        put(defaults, "avp_predator:hunt/kill_wither", 50);
        put(defaults, "avp_predator:hunt/kill_warden", 50);
        // Post-hunt: only reachable once hunted, so they never decide an unlock.
        put(defaults, "avp_predator:hunt/survive_the_hunt", 50);
        put(defaults, "avp_predator:hunt/hunters_trophy", 50);
        put(defaults, "avp_predator:hunt/veritanium_set", 40);
        // Nov 23 - the Youngblood Challenge. [stated] "the advancements give an honor boost too since you only get them
        // once. i say 500 and 100 to match their usual bonus too." ⚠ Above the usual 50 cap on purpose - his numbers.
        put(defaults, "avp_predator:hunt/blood_to_rights", 500);
        put(defaults, "avp_predator:hunt/threes_a_crowd", 100);
        return defaults;
    }

    // ---------------------------------------------------------------- Nov 23: the Youngblood Challenge

    /** My default, put to him Nov 23: a 1 in 20 chance per player per in-game day. 0 turns the event off. */
    public static final int DEFAULT_CHALLENGE_CHANCE = 20;

    /** [stated] 500 bonus honor for winning all three one-on-one. */
    public static final int DEFAULT_CHALLENGE_HONORABLE_BONUS = 500;

    /** [stated] 100 bonus honor for beating all three at once (not for a coward). */
    public static final int DEFAULT_CHALLENGE_GROUP_BONUS = 100;

    /** Advancements added after a config may already exist; they are added to an older file's list once. */
    private static final String[] ADDED_LATER = { "avp_predator:hunt/blood_to_rights", "avp_predator:hunt/threes_a_crowd" };

    private static int challengeChance = DEFAULT_CHALLENGE_CHANCE;

    private static int challengeHonorableBonus = DEFAULT_CHALLENGE_HONORABLE_BONUS;

    private static int challengeGroupBonus = DEFAULT_CHALLENGE_GROUP_BONUS;

    /** {@return one in this many: a player's chance per in-game day of a Youngblood Challenge appearing; 0 = never} */
    public static int challengeChancePerDay() {
        return challengeChance;
    }

    public static int challengeHonorableBonus() {
        return challengeHonorableBonus;
    }

    public static int challengeGroupBonus() {
        return challengeGroupBonus;
    }

    private static JsonObject challengeJson() {
        var json = new JsonObject();
        json.addProperty(
            "_comment",
            "The Youngblood Challenge event. chance_per_day: one in this many, per player per in-game day, in desert,"
                + " badlands and savanna, never jungle (0 = off). honorable_bonus: honor for beating all three one on one."
                + " group_bonus: honor for beating all three at once. These are on top of the advancements' own honor."
        );
        json.addProperty("chance_per_day", DEFAULT_CHALLENGE_CHANCE);
        json.addProperty("honorable_bonus", DEFAULT_CHALLENGE_HONORABLE_BONUS);
        json.addProperty("group_bonus", DEFAULT_CHALLENGE_GROUP_BONUS);
        return json;
    }

    // ---------------------------------------------------------------- Nov 29: Tracker bounties

    /** [stated] Nov 29 - "id say 5 one game day": bounties a player may take from the Tracker per in-game day. */
    public static final int DEFAULT_BOUNTY_DAILY_LIMIT = 5;

    /** Menu data is sent as a short (checked in ClientboundContainerSetDataPacket), so honor stays under this. */
    private static final int MAX_BOUNTY_HONOR = 30000;

    private static int bountyDailyLimit = DEFAULT_BOUNTY_DAILY_LIMIT;

    /** Quarry name in lower case to its honor; a quarry not listed pays its built-in default. */
    private static Map<String, Integer> bountyHonor = Map.of();

    /** {@return how many bounties a player may take per in-game day; 0 = no limit} */
    public static int bountyDailyLimit() {
        return bountyDailyLimit;
    }

    /** {@return the honor a finished bounty on {@code quarry} pays} */
    public static int bountyHonor(com.predator.common.gameplay.workstation.bounty.BountyQuarry quarry) {
        var value = bountyHonor.get(quarry.name().toLowerCase(java.util.Locale.ROOT));
        return value == null ? quarry.defaultHonor() : value;
    }

    private static JsonObject bountiesJson() {
        var json = new JsonObject();
        json.addProperty(
            "_comment",
            "Tracker Table bounties. daily_limit: how many bounties one player may take per in-game day (0 = no limit)."
                + " honor: what each finished bounty pays. A Bounty Map keeps the honor written on it when it was taken."
        );
        json.addProperty("daily_limit", DEFAULT_BOUNTY_DAILY_LIMIT);
        var honor = new JsonObject();
        for (var quarry : com.predator.common.gameplay.workstation.bounty.BountyQuarry.values()) {
            honor.addProperty(quarry.name().toLowerCase(java.util.Locale.ROOT), quarry.defaultHonor());
        }
        json.add("honor", honor);
        return json;
    }

    private static void readBounties(JsonObject json) {
        if (json.has("daily_limit")) {
            bountyDailyLimit = Math.max(0, Math.min(1000, json.get("daily_limit").getAsInt()));
        }
        if (json.has("honor")) {
            var read = new LinkedHashMap<String, Integer>();
            for (var entry : json.getAsJsonObject("honor").entrySet()) {
                try {
                    read.put(
                        entry.getKey().toLowerCase(java.util.Locale.ROOT),
                        Math.max(0, Math.min(MAX_BOUNTY_HONOR, entry.getValue().getAsInt()))
                    );
                } catch (RuntimeException exception) {
                    Predator.LOGGER.warn("{}: bounty honor for '{}' is not a number; skipped.", FILE_NAME, entry.getKey());
                }
            }
            bountyHonor = read;
        }
    }

    private static void readChallenge(JsonObject json) {
        if (json.has("chance_per_day")) {
            challengeChance = Math.max(0, json.get("chance_per_day").getAsInt());
        }
        if (json.has("honorable_bonus")) {
            challengeHonorableBonus = Math.max(0, json.get("honorable_bonus").getAsInt());
        }
        if (json.has("group_bonus")) {
            challengeGroupBonus = Math.max(0, json.get("group_bonus").getAsInt());
        }
    }

    private static void put(Map<String, Integer> map, String id, int honor) {
        map.put(id, honor);
    }

    /** Reads the config, writing the defaults first if it does not exist. Called at mod init. */
    public static void load() {
        var path = path();

        try {
            if (Files.notExists(path)) {
                save(path);
                Predator.LOGGER.info("Honor config: wrote a fresh {} with the built-in honor list", FILE_NAME);

                return;
            }

            var json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();

            if (json.has("unlock_threshold")) {
                unlockThreshold = Math.max(0, json.get("unlock_threshold").getAsInt());
            }

            if (json.has("advancements")) {
                var read = new LinkedHashMap<String, Integer>();

                for (var entry : json.getAsJsonObject("advancements").entrySet()) {
                    try {
                        if (ResourceLocation.tryParse(entry.getKey()) == null) {
                            Predator.LOGGER.warn("{}: '{}' is not a valid advancement id; skipped.", FILE_NAME, entry.getKey());
                            continue;
                        }

                        read.put(entry.getKey(), Math.max(0, entry.getValue().getAsInt()));
                    } catch (RuntimeException exception) {
                        Predator.LOGGER.warn("{}: honor for '{}' is not a number; skipped.", FILE_NAME, entry.getKey());
                    }
                }

                // Nov 23 - an older file's list is the whole list (it replaces the defaults), so the challenge's two
                // advancements are added to it once; a pack that later deletes them keeps them deleted.
                var advancements = json.getAsJsonObject("advancements");
                var added = false;

                for (var id : ADDED_LATER) {
                    if (!advancements.has(id) && !json.has("_added_" + id)) {
                        advancements.addProperty(id, DEFAULTS.get(id));
                        json.addProperty("_added_" + id, true);
                        read.put(id, DEFAULTS.get(id));
                        added = true;
                    }
                }

                if (added) {
                    Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(json));
                    Predator.LOGGER.info("Honor config: added the Youngblood Challenge advancements to {}", FILE_NAME);
                }

                values = read;
            }

            // Nov 23 - the challenge block, on its own like the others.
            try {
                if (json.has("challenge")) {
                    readChallenge(json.getAsJsonObject("challenge"));
                } else {
                    json.add("challenge", challengeJson());
                    Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(json));
                    Predator.LOGGER.info("Honor config: added the challenge block to {}", FILE_NAME);
                }
            } catch (Exception exception) {
                challengeChance = DEFAULT_CHALLENGE_CHANCE;
                challengeHonorableBonus = DEFAULT_CHALLENGE_HONORABLE_BONUS;
                challengeGroupBonus = DEFAULT_CHALLENGE_GROUP_BONUS;
                Predator.LOGGER.warn("{}: the challenge block could not be read; using defaults ({})", FILE_NAME, exception.getMessage());
            }

            // Nov 29 - the bounties block, on its own like the others; an older file simply gets it added.
            try {
                if (json.has("bounties")) {
                    readBounties(json.getAsJsonObject("bounties"));
                } else {
                    json.add("bounties", bountiesJson());
                    Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(json));
                    Predator.LOGGER.info("Honor config: added the bounties block to {}", FILE_NAME);
                }
            } catch (Exception exception) {
                bountyDailyLimit = DEFAULT_BOUNTY_DAILY_LIMIT;
                bountyHonor = Map.of();
                Predator.LOGGER.warn("{}: the bounties block could not be read; using defaults ({})", FILE_NAME, exception.getMessage());
            }

            // Nov 8 - the worshippers block, on its own like the hunters block: a bad value never resets the rest, and
            // a
            // file written before it existed simply gets it added.
            try {
                if (json.has("worshippers")) {
                    readWorshippers(json.getAsJsonObject("worshippers"));
                } else {
                    json.add("worshippers", worshippersJson());
                    Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(json));
                    Predator.LOGGER.info("Honor config: added the worshippers block to {}", FILE_NAME);
                }
            } catch (Exception exception) {
                tradesPerHonor = DEFAULT_TRADES_PER_HONOR;
                levelHonor = DEFAULT_LEVEL_HONOR.clone();
                Predator.LOGGER.warn("{}: the worshippers block could not be read; using defaults ({})", FILE_NAME, exception.getMessage());
            }

            // ⚠ The hunters block is handled on its own, so a typo in it — or a read-only file that cannot take the
            // added block — never throws the whole config back to defaults and loses a pack's advancement list.
            try {
                if (json.has("hunters")) {
                    var hunters = json.getAsJsonObject("hunters");

                    // Nov 29 - the raised Hunter kill honor. A file whose kill_honor is still exactly the old defaults
                    // moves to the new ones; a pack that set its own numbers keeps them. Done once (the marker).
                    if (!json.has(KILL_HONOR_MIGRATED)) {
                        if (hunters.has("kill_honor")) {
                            var kills = hunters.getAsJsonObject("kill_honor");
                            var untouched = true;

                            for (var rung = 0; rung < LADDER_NAMES.length; rung++) {
                                if (!kills.has(LADDER_NAMES[rung]) || kills.get(LADDER_NAMES[rung]).getAsInt() != OLD_KILL_HONOR[rung]) {
                                    untouched = false;
                                }
                            }

                            if (untouched) {
                                for (var rung = 0; rung < LADDER_NAMES.length; rung++) {
                                    kills.addProperty(LADDER_NAMES[rung], DEFAULT_KILL_HONOR[rung]);
                                }

                                Predator.LOGGER.info("Honor config: raised the Hunter kill honor in {}", FILE_NAME);
                            }
                        }

                        if (hunters.has("loss_honor") && hunters.get("loss_honor").getAsInt() == OLD_LOSS_HONOR) {
                            hunters.addProperty("loss_honor", DEFAULT_LOSS_HONOR);
                            Predator.LOGGER.info("Honor config: raised the Hunter loss honor in {}", FILE_NAME);
                        }

                        json.addProperty(KILL_HONOR_MIGRATED, true);
                        Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(json));
                    }

                    readHunters(hunters);

                    // Nov 29 - the ladder's settings no longer do anything: taken out, so no one edits them for
                    // nothing.
                    if (stripLadder(hunters)) {
                        Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(json));
                        Predator.LOGGER.info("Honor config: removed the old Hunter ladder settings from {}", FILE_NAME);
                    }

                    // Oct 16: a file written before loss_honor existed gets the line added, nothing else touched.
                    if (!hunters.has("loss_honor")) {
                        hunters.addProperty("loss_honor", DEFAULT_LOSS_HONOR);
                        Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(json));
                        Predator.LOGGER.info("Honor config: added loss_honor to {}", FILE_NAME);
                    }
                } else {
                    // A file written before the ladder existed: the block is added with the defaults, and nothing
                    // else in the file is touched.
                    json.add("hunters", huntersJson());
                    Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(json));
                    Predator.LOGGER.info("Honor config: added the hunters block to {}", FILE_NAME);
                }
            } catch (Exception exception) {
                killHonor = DEFAULT_KILL_HONOR.clone();
                lossHonor = DEFAULT_LOSS_HONOR;
                Predator.LOGGER.warn("{}: could not read or add the hunters block; using its defaults.", FILE_NAME, exception);
            }

            // Nov 30 - [stated] keep the player's values and add every option they are missing, so an old file never
            // has to be deleted. Only missing keys are added; the advancement list is the player's own, entry by entry,
            // so nothing is added inside it (a removed entry stays removed).
            com.blib.api.common.settings.v1.JsonFileSettings.fillMissing(path, defaultsJson(), "advancements");
        } catch (Exception exception) {
            // ⚠ Swallowed on purpose: a typo in a config must not stop the game booting.
            values = DEFAULTS;
            unlockThreshold = DEFAULT_UNLOCK_THRESHOLD;
            killHonor = DEFAULT_KILL_HONOR.clone();
            lossHonor = DEFAULT_LOSS_HONOR;
            Predator.LOGGER.warn("Could not read {}; using the built-in honor list.", FILE_NAME, exception);
        }
    }

    private static void save(Path path) throws IOException {
        var root = defaultsJson();

        Files.createDirectories(path.getParent());
        Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(root));
    }

    /** The whole file as first written, every value at its default. */
    private static JsonObject defaultsJson() {
        var root = new JsonObject();
        root.addProperty(
            "_comment",
            "Yautja honor. Each advancement id is worth this much honor, once, when a player earns it."
                + " A player who reaches unlock_threshold becomes worthy of being hunted."
                + " The advancements block REPLACES the built-in list, so entries can be removed."
                + " Ids from mods that are not installed are simply never awarded. Delete this file to restore defaults."
        );
        root.addProperty("unlock_threshold", DEFAULT_UNLOCK_THRESHOLD);

        var list = new JsonObject();
        DEFAULTS.forEach(list::addProperty);
        root.add("advancements", list);
        root.add("hunters", huntersJson());
        root.add("worshippers", worshippersJson());
        root.add("challenge", challengeJson());
        root.add("bounties", bountiesJson());
        root.addProperty(KILL_HONOR_MIGRATED, true);
        return root;
    }

    /** Reads the hunters block field by field; anything missing or malformed keeps its default. */
    private static void readHunters(JsonObject hunters) {
        if (hunters.has("loss_honor")) {
            lossHonor = Math.max(0, Math.min(1000, hunters.get("loss_honor").getAsInt()));
        }

        if (hunters.has("kill_honor")) {
            var kills = hunters.getAsJsonObject("kill_honor");

            for (var rung = 0; rung < LADDER_NAMES.length; rung++) {
                if (kills.has(LADDER_NAMES[rung])) {
                    killHonor[rung] = Math.max(0, Math.min(MAX_KILL_HONOR, kills.get(LADDER_NAMES[rung]).getAsInt()));
                }
            }
        }
    }

    private static final String HUNTERS_COMMENT = "The Hunter's tier follows the player's Jungle Clan rank. kill_honor is paid for"
        + " each Hunter killed. loss_honor is taken when a player's own Hunter kills them, but never below"
        + " unlock_threshold, so a player who has been hunted always stays huntable.";

    private static JsonObject huntersJson() {
        var hunters = new JsonObject();
        hunters.addProperty("_comment", HUNTERS_COMMENT);
        hunters.addProperty("loss_honor", DEFAULT_LOSS_HONOR);

        var kills = new JsonObject();

        for (var rung = 0; rung < LADDER_NAMES.length; rung++) {
            kills.addProperty(LADDER_NAMES[rung], DEFAULT_KILL_HONOR[rung]);
        }

        hunters.add("kill_honor", kills);

        return hunters;
    }

    /** Takes the old ladder settings out of a hunters block. {@return whether anything was removed} */
    private static boolean stripLadder(JsonObject hunters) {
        var changed = hunters.remove("ladder_step") != null;
        changed |= hunters.remove("tier_unlock_honor") != null;

        if (changed) {
            hunters.addProperty("_comment", HUNTERS_COMMENT);
        }

        return changed;
    }

    private static Path path() {
        return BLibAPI.getGameDirectory().resolve(CONFIG_DIR).resolve(FILE_NAME);
    }
}
