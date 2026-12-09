package com.predator.common.gameplay.item.gauntlet;

import java.util.Locale;

/**
 * What a gauntlet can be set to fire, cycled with shift+right-click in declaration order. A missing consumable reports
 * "no ammo", a missing device "not equipped". An unknown saved name (such as the old "shield") falls back to DART via
 * {@link #byName}.
 */
public enum GauntletAmmo {

    /** Consumable - lives in the ammunition slots. */
    DART(true, "veritanium_dart"),
    /** Incendiary rounds, right after the dart. */
    FIRE_PELLET(true, "fire_pellet"),

    NET(true, "net"),

    /** The chain whip: a grapple fired from the gauntlet, not consumed, so a missing one reads "not equipped". */
    CHAIN_WHIP(false, "chain_whip"),

    /** Fired from the gauntlet; spent to fire, handed back when it returns. */
    PLASMA_SHURIKEN(true, "plasma_shuriken"),

    /**
     * The hand caster, loaded into an ammo slot and fired from the shoulder. Not consumed (it spends its own shots) and
     * not fired through GauntletLauncher: hold right-click to charge, release to fire (ShoulderCaster).
     */
    PLASMA_CASTER(false, "hand_caster");

    private static final GauntletAmmo[] VALUES = values();

    private final boolean consumable;

    private final String itemPath;

    GauntletAmmo(boolean consumable, String itemPath) {
        this.consumable = consumable;
        this.itemPath = itemPath;
    }

    public boolean consumable() {
        return consumable;
    }

    /** {@return the registry path of the item this fires} */
    public String itemPath() {
        return itemPath;
    }

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String nameKey() {
        return "gauntlet.avp_predator.ammo." + serializedName();
    }

    public String missingKey() {
        return consumable ? "gauntlet.avp_predator.no_ammo" : "gauntlet.avp_predator.not_equipped";
    }

    public GauntletAmmo next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    public static GauntletAmmo byName(String name) {
        for (var value : VALUES) {
            if (value.serializedName().equalsIgnoreCase(name)) {
                return value;
            }
        }

        return DART;
    }
}
