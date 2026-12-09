package com.predator.common.gameplay.entity.living.yautja;

import java.util.Locale;

/**
 * The yautja's body model - which geo file it is drawn with. Every body is the Jungle body's size (shared hitbox) and
 * runs {@code yautja_jungle.animation.json}. The body is synced data on one entity type, so everything naming
 * {@code avp_predator:yautja_jungle} covers all of them.
 */
public enum YautjaBody {

    /** The classic body - Unblooded, Blooded and Elite. */
    JUNGLE("yautja_jungle"),
    /** A bulkier model - Youngblood, Blooded and Elite. Shares the Jungle UV layout. */
    BRUTE("yautja_brute"),
    ELDER("yautja_elder"),
    BRUTE_LEADER("yautja_brute_leader"),
    ANCIENT("yautja_ancient"),
    /** The first Champion. The missing mandible is intentional. */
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
