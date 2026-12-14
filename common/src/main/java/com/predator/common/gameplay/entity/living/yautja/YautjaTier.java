package com.predator.common.gameplay.entity.living.yautja;

import com.predator.common.config.YautjaTierConfig;

import java.util.Locale;

/**
 * The yautja class ranks and the numbers behind each. The classic spawn egg and a plain /summon give {@link #BLOODED};
 * natural spawns are 75% Youngblood and 25% Blooded, and each class spawn egg gives its own class. Hunter bonuses are
 * inverted on purpose: low tiers get the biggest bonus (+10% stats, +30% health) and Clan Leader the smallest (+2%,
 * +10%), because armour and toughness compound at high tiers.
 */
public enum YautjaTier {

    /**
     * Tier 0, not yet blooded: Youngblood's stats minus 5% with the same health, so it hits softer but takes as many
     * hits. Its hunter bonus matches Youngblood's.
     */
    UNBLOODED(
        130.0, 9.5, 4.75, 9.5, 0.33, 8.55, 0.095F, 0.10, 0.30, 0.95, 0.95
    ),

    YOUNGBLOOD(
        130.0, 10.0, 5.0, 10.0, 0.35, 9.0, 0.10F, 0.10, 0.30, 1.0, 1.0
    ),
    BLOODED(
        150.0, 11.0, 6.0, 11.0, 0.50, 12.0, 0.12F, 0.08, 0.15, 1.1, 1.33
    ),
    ELITE(
        220.0, 13.0, 8.0, 13.0, 0.65, 15.0, 0.15F, 0.06, 0.10, 1.3, 1.67
    ),
    ELDER(
        350.0, 15.0, 10.0, 16.0, 0.80, 18.0, 0.18F, 0.04, 0.10, 1.6, 2.0
    ),
    CLAN_LEADER(
        550.0, 17.0, 12.0, 20.0, 1.00, 24.0, 0.20F, 0.02, 0.10, 2.0, 2.67
    );

    /**
     * The tier a yautja starts with: what the classic spawn egg and a plain /summon produce, and what natural spawns
     * keep the 25% of the time they do not become Youngbloods. Changing it rebalances every existing world.
     */
    public static final YautjaTier DEFAULT = BLOODED;

    private static final YautjaTier[] VALUES = values();

    private final double health;

    private final double armor;

    private final double toughness;

    private final double damage;

    private final double knockbackResistance;

    private final double casterDamage;

    private final float deflectChance;

    private final double hunterStatBonus;

    private final double hunterHealthBonus;

    /**
     * Multiplier on every muscle-thrown weapon's flat damage (combi stick, shuriken, smart disc). Youngblood is 1.0;
     * the curve follows melee's.
     */
    private final double thrownDamage;

    /**
     * Multiplier for device-powered weapons (wrist dart, fire pellet, plasma bow): tier means better equipment, so the
     * curve follows the caster's progression. The plasma caster itself is not multiplied; it has its own per-tier
     * {@code casterDamage}.
     */
    private final double techDamage;

    YautjaTier(
        double health,
        double armor,
        double toughness,
        double damage,
        double knockbackResistance,
        double casterDamage,
        float deflectChance,
        double hunterStatBonus,
        double hunterHealthBonus,
        double thrownDamage,
        double techDamage
    ) {
        this.health = health;
        this.armor = armor;
        this.toughness = toughness;
        this.damage = damage;
        this.knockbackResistance = knockbackResistance;
        this.casterDamage = casterDamage;
        this.deflectChance = deflectChance;
        this.hunterStatBonus = hunterStatBonus;
        this.hunterHealthBonus = hunterHealthBonus;
        this.thrownDamage = thrownDamage;
        this.techDamage = techDamage;
    }

    /**
     * {@return this tier's coded defaults} The config overrides these per field; anything missing or malformed falls
     * back here.
     */
    public YautjaTierConfig.TierStats defaults() {
        return new YautjaTierConfig.TierStats(
            health,
            armor,
            toughness,
            damage,
            knockbackResistance,
            casterDamage,
            thrownDamage,
            techDamage,
            deflectChance,
            hunterStatBonus,
            hunterHealthBonus
        );
    }

    /** {@return the multiplier this tier applies to every thrown weapon's damage} */
    public double thrownDamage(boolean hunter) {
        return scaled(YautjaTierConfig.get(this).thrownDamage(), hunter);
    }

    /** {@return {@code base} scaled by the thrower's tier, or unchanged if the thrower is not a yautja} */
    public static float scaleThrown(@org.jetbrains.annotations.Nullable net.minecraft.world.entity.Entity thrower, float base) {
        if (thrower instanceof Yautja yautja) {
            return (float) (base * yautja.getTier().thrownDamage(yautja.isHunter()) * yautja.championScale());
        }

        return base;
    }

    /** {@return the multiplier this tier applies to device-powered weapons} See {@link #techDamage}. */
    public double techDamage(boolean hunter) {
        return scaled(YautjaTierConfig.get(this).techDamage(), hunter);
    }

    /** {@return {@code base} scaled by the wielder's tech tier, or unchanged if the wielder is not a yautja} */
    public static float scaleTech(@org.jetbrains.annotations.Nullable net.minecraft.world.entity.Entity wielder, float base) {
        if (wielder instanceof Yautja yautja) {
            return (float) (base * yautja.getTier().techDamage(yautja.isHunter()) * yautja.championScale());
        }

        return base;
    }

    /** Health uses its own hunter bonus; the other stats share the stat bonus. */
    public double health(boolean hunter) {
        var stats = YautjaTierConfig.get(this);

        return hunter ? stats.health() * (1.0 + stats.hunterHealthBonus()) : stats.health();
    }

    public double armor(boolean hunter) {
        return scaled(YautjaTierConfig.get(this).armor(), hunter);
    }

    public double toughness(boolean hunter) {
        return scaled(YautjaTierConfig.get(this).toughness(), hunter);
    }

    public double damage(boolean hunter) {
        return scaled(YautjaTierConfig.get(this).damage(), hunter);
    }

    public double casterDamage(boolean hunter) {
        return scaled(YautjaTierConfig.get(this).casterDamage(), hunter);
    }

    public double knockbackResistance() {
        return YautjaTierConfig.get(this).knockbackResistance();
    }

    /**
     * {@return whether being outnumbered alone makes this tier give ground} The young back off, the hardened do not.
     * Every tier still falls back when losing health fast.
     */
    public boolean fallsBackWhenOutnumbered() {
        return ordinal() <= BLOODED.ordinal();
    }

    /** Not scaled by the hunter bonus: a chance is already a multiplier. */
    public float deflectChance() {
        return YautjaTierConfig.get(this).deflectChance();
    }

    /** Reads the hunter bonus from the config too, so a retuned tier does not keep the default bonus. */
    private double scaled(double value, boolean hunter) {
        return hunter ? value * (1.0 + YautjaTierConfig.get(this).hunterStatBonus()) : value;
    }

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static YautjaTier byName(String name) {
        for (var tier : VALUES) {
            if (tier.serializedName().equalsIgnoreCase(name)) {
                return tier;
            }
        }

        return DEFAULT;
    }
}
