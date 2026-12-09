package com.predator.common.gameplay.item.gauntlet;

import java.util.Locale;

/**
 * The shoulder caster's targeting mode, chosen with the targeting hotkey (X by default) and remembered per gauntlet.
 * The hotkey cycles auto fire, auto target, off. Every mode but OFF needs the predator mask; a gauntlet with nothing
 * stored is on AUTO_TARGET.
 */
public enum CasterTargetingMode {

    /** Locks on, then charges and fires by itself at the locked target, again each time the caster is ready. */
    AUTO_FIRE,

    /** Locks on; the player charges and fires with right-click. */
    AUTO_TARGET,

    /** No target, no lock, no lasers: the caster follows the look and fires where the player looks. */
    OFF;

    private static final CasterTargetingMode[] VALUES = values();

    /** The default for a gauntlet with no mode stored. */
    public static final CasterTargetingMode DEFAULT = AUTO_TARGET;

    /** {@return the next mode the hotkey steps to} */
    public CasterTargetingMode next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    /** {@return the name it is stored under on the gauntlet} A string, so reordering the modes never changes one. */
    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** {@return the mode stored under {@code name}, or the default} */
    public static CasterTargetingMode byName(String name) {
        for (var value : VALUES) {
            if (value.serializedName().equals(name)) {
                return value;
            }
        }

        return DEFAULT;
    }
}
