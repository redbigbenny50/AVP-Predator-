package com.predator.common.gameplay.entity.living.yautja;

import java.util.Locale;

/**
 * The yautja's BODY MODEL - which geo file it is drawn with.
 * <p>
 * Nov 23 - [stated] the team added new bodies for the tiers. All of them are the same size as the Jungle body (checked
 * Nov 23), so they share its hitbox, and all of them run the SAME animation file, {@code yautja_jungle.animation.json}
 * - [stated] "they should use the same animations as whats already uploaded".
 * <p>
 * ⚠ One entity type, many bodies: the body is synced data on the yautja, not a separate entity, so every tag, target
 * list and cross-mod check that names {@code avp_predator:yautja_jungle} keeps working for all of them.
 */
public enum YautjaBody {

    /** The classic body - Unblooded, Blooded and Elite. */
    JUNGLE("yautja_jungle"),
    /** [stated] "brute is a bulkier model" - Youngblood, Blooded and Elite. Shares the Jungle UV layout. */
    BRUTE("yautja_brute"),
    ELDER("yautja_elder"),
    BRUTE_LEADER("yautja_brute_leader"),
    ANCIENT("yautja_ancient"),
    /** The first Champion. [stated] the Wolf has a mandible missing on purpose. */
    WOLF("yautja_wolf");

    private static final YautjaBody[] VALUES = values();

    private final String geo;

    YautjaBody(String geo) {
        this.geo = geo;
    }

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** {@return the geo file name under geo/entity, without .geo.json} */
    public String geo() {
        return geo;
    }

    public static YautjaBody byName(String name) {
        for (var body : VALUES) {
            if (body.serializedName().equalsIgnoreCase(name)) {
                return body;
            }
        }

        return JUNGLE;
    }
}
