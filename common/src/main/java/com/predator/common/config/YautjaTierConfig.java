package com.predator.common.config;

import com.blib.api.BLibAPI;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.predator.Predator;
import com.predator.common.gameplay.entity.living.yautja.YautjaTier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

/**
 * Per-tier yautja stats, overridable from {@code config/avp_predator-tiers.json} (JSON via Gson, like avp_alien's
 * {@code HiveConfigFile}). The file is written with every default on first run. Defaults live in the tier enum; a
 * missing or bad file, tier or field falls back to them, so a bad edit costs one number and never stops loading.
 */
public final class YautjaTierConfig {

    private static final String FILE_NAME = "avp_predator-tiers.json";

    private static final String CONFIG_DIR = "config";

    private static final Map<YautjaTier, TierStats> OVERRIDES = new EnumMap<>(YautjaTier.class);

    /** Champions get 15% on top of their tier. */
    public static final double DEFAULT_CHAMPION_BONUS = 0.15;

    private static double championBonus = DEFAULT_CHAMPION_BONUS;

    /** {@return the extra a Champion (the Wolf, and later ones) gets on top of its tier, as a fraction} */
    public static double championBonus() {
        return championBonus;
    }

    private YautjaTierConfig() {
        throw new UnsupportedOperationException();
    }

    /** One tier's numbers. A record, so a partially-read tier cannot be half-applied. */
    public record TierStats(
        double health,
        double armor,
        double toughness,
        double damage,
        double knockbackResistance,
        double casterDamage,
        double thrownDamage,
        double techDamage,
        float deflectChance,
        double hunterStatBonus,
        double hunterHealthBonus
    ) {}

    /** {@return the configured stats for a tier, or its coded defaults} */
    public static TierStats get(YautjaTier tier) {
        return OVERRIDES.getOrDefault(tier, tier.defaults());
    }

    /**
     * Reads the config, writing defaults first if it does not exist. Called at mod init, before any yautja can spawn:
     * attributes are written at spawn.
     */
    public static void load() {
        var path = path();

        try {
            if (Files.notExists(path)) {
                save(path);
                Predator.LOGGER.info("Tier config: wrote a fresh {} with every value at its default", FILE_NAME);

                return;
            }

            var json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();

            // Absent from files written before Champions existed; the default stands until it is added.
            championBonus = number(json, "champion_bonus", DEFAULT_CHAMPION_BONUS);

            for (var tier : YautjaTier.values()) {
                if (json.has(tier.serializedName())) {
                    OVERRIDES.put(tier, read(json.getAsJsonObject(tier.serializedName()), tier.defaults()));
                }
            }

            // Older files carry an out-of-date note; refresh only the note, every value stays as the player set it.
            var note = defaultsJson().get("_comment");

            if (!note.equals(json.get("_comment"))) {
                json.add("_comment", note);
                Files.writeString(path, new com.google.gson.GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(json));
            }

            // Keep the player's values and add every option an older file is missing.
            com.blib.api.common.settings.v1.JsonFileSettings.fillMissing(path, defaultsJson());
        } catch (Exception exception) {
            // Swallowed on purpose: a config typo must not stop the game booting. Every tier uses its coded defaults.
            Predator.LOGGER.warn("Could not read {}; using default yautja tier stats.", FILE_NAME, exception);
        }
    }

    /** Field by field, so an edit that omits or misspells one key loses only that value. */
    private static TierStats read(JsonObject json, TierStats defaults) {
        return new TierStats(
            number(json, "health", defaults.health()),
            number(json, "armor", defaults.armor()),
            number(json, "toughness", defaults.toughness()),
            number(json, "damage", defaults.damage()),
            number(json, "knockback_resistance", defaults.knockbackResistance()),
            number(json, "caster_damage", defaults.casterDamage()),
            number(json, "thrown_damage", defaults.thrownDamage()),
            number(json, "tech_damage", defaults.techDamage()),
            (float) number(json, "deflect_chance", defaults.deflectChance()),
            number(json, "hunter_stat_bonus", defaults.hunterStatBonus()),
            number(json, "hunter_health_bonus", defaults.hunterHealthBonus())
        );
    }

    /** A value that will not parse falls back rather than throwing. */
    private static double number(JsonObject json, String key, double fallback) {
        if (!json.has(key)) {
            return fallback;
        }

        try {
            return json.get(key).getAsDouble();
        } catch (RuntimeException exception) {
            Predator.LOGGER.warn("{} in {} is not a number; using {}.", key, FILE_NAME, fallback);

            return fallback;
        }
    }

    private static void save(Path path) throws IOException {
        var root = defaultsJson();

        Files.createDirectories(path.getParent());
        Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(root));
    }

    /** {@return the config file}, for the settings screen. */
    public static Path configPath() {
        return path();
    }

    /** The whole file as first written, every value at its default. */
    private static JsonObject defaultsJson() {
        var root = new JsonObject();

        root.addProperty(
            "_comment",
            "Yautja class ranks. deflect_chance is 0..1; hunter_* are the extra a HUNTER gets on top, as a fraction."
                + " Natural spawns are 75% youngblood and 25% blooded; the classic spawn egg and /summon give blooded."
                + " champion_bonus is the extra a Champion (the Wolf) gets on"
                + " top of its tier, as a fraction. Delete this file to restore defaults."
        );

        root.addProperty("champion_bonus", DEFAULT_CHAMPION_BONUS);

        for (var tier : YautjaTier.values()) {
            var stats = tier.defaults();
            var entry = new JsonObject();

            entry.addProperty("health", stats.health());
            entry.addProperty("armor", stats.armor());
            entry.addProperty("toughness", stats.toughness());
            entry.addProperty("damage", stats.damage());
            entry.addProperty("knockback_resistance", stats.knockbackResistance());
            entry.addProperty("caster_damage", stats.casterDamage());
            entry.addProperty("thrown_damage", stats.thrownDamage());
            entry.addProperty("tech_damage", stats.techDamage());
            entry.addProperty("deflect_chance", stats.deflectChance());
            entry.addProperty("hunter_stat_bonus", stats.hunterStatBonus());
            entry.addProperty("hunter_health_bonus", stats.hunterHealthBonus());

            root.add(tier.serializedName(), entry);
        }

        return root;
    }

    /**
     * Resolved through {@code BLibAPI.getGameDirectory()}, not a bare relative path, so it works on both loaders. Takes
     * no {@code MinecraftServer}: tier stats are needed at mod init, before a server exists.
     */
    private static Path path() {
        return BLibAPI.getGameDirectory().resolve(CONFIG_DIR).resolve(FILE_NAME);
    }
}
