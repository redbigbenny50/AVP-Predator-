package com.predator.common.gameplay.item.gauntlet;

import java.util.Locale;

/**
 * Nov 21 - the shoulder caster's targeting mode, chosen with the targeting hotkey (X by default) and remembered per
 * gauntlet. [stated] "autofire locks on and auto charges and shoot / auto target just the auto targeting player hits
 * right click to shoot and off". Every mode but OFF needs the predator mask.
 * <p>
 * The hotkey steps through them in his order - auto fire, auto target, off, then round again. A gauntlet with nothing
 * stored is on AUTO_TARGET, what the caster did before the modes existed.
 */
public enum CasterTargetingMode {

    /** Locks on, then charges and fires by itself at the locked target, again each time the caster is ready. */
    AUTO_FIRE,

    /** Locks on; the player charges and fires with right-click. */
    AUTO_TARGET,

    /** No target, no lock, no lasers - the caster follows the look and fires where the player looks. */
    OFF;

    private static final CasterTargetingMode[] VALUES = values();

    /** The default for a gauntlet with no mode stored. */
    public static final CasterTargetingMode DEFAULT = AUTO_TARGET;

    /** {@return the next mode the hotkey steps to} */
    public CasterTargetingMode next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    /**
     * {@return the name it is stored under on the gauntlet - a string, so reordering the modes never reinterprets one}
     */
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
