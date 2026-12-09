package com.predator.common.gameplay.entity.living.yautja;

import java.util.Locale;

/**
 * The yautja's skin texture. Which skins a yautja may roll is decided by its {@link YautjaClass}. NORMAL (the classic
 * Jungle skin), TIGER and BRUSH keep their old saved names so existing yautja keep their look.
 * <p>
 * Jungle and Brute bodies share one UV layout, so their skins work on either; the Elder, Brute Leader, Ancient and Wolf
 * skins fit their own body only.
 */
public enum YautjaVariant {

    NORMAL("yautja_jungle"),
    TIGER("yautja_jungle_tiger"),
    BRUSH("yautja_jungle_brush"),
    YOUNGBLOOD("yautja_youngblood"),
    ELDER("yautja_elder"),
    ELDER_STRIPED("yautja_elder_striped"),
    GREYBACK("yautja_greyback"),
    LEADER("yautja_leader"),
    LEADER_STRIPED("yautja_leader_striped"),
    ANCIENT("yautja_ancient"),
    ANCIENT_STRIPED("yautja_ancient_striped"),
    WOLF("yautja_wolf");

    private static final YautjaVariant[] VALUES = values();

    private final String texture;

    YautjaVariant(String texture) {
        this.texture = texture;
    }

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** {@return the texture file name under textures/entity, without .png} */
    public String texture() {
        return texture;
    }

    /** Unknown names (a typo in a /summon, a skin removed later) fall back to the classic Jungle skin. */
    public static YautjaVariant byName(String name) {
        for (var variant : VALUES) {
            if (variant.serializedName().equalsIgnoreCase(name)) {
                return variant;
            }
        }

        // The classic skin is also accepted as "jungle".
        if ("jungle".equalsIgnoreCase(name)) {
            return NORMAL;
        }

        return NORMAL;
    }
}
