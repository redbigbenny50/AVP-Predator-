package com.predator.common.gameplay.entity.living.yautja;

import java.util.Locale;

/**
 * The yautja's ARMOUR SET - the armour texture drawn over its body.
 * <p>
 * Nov 23 - [stated] the team added an armour set per tier (TEXTURE_DISTRIBUTION.txt). Which sets a yautja may roll is
 * decided by its {@link YautjaClass}; this enum only names them and says where each texture lives.
 * <p>
 * ⚠⚠ THE TWO OLD SETS WERE RENAMED, NOT REMOVED. Checked pixel by pixel on Nov 23: the old base set is the new JH87 and
 * the old "alt1" set is the new Scout. REGULAR and ALT1 keep their saved names ("regular", "alt1") so every yautja
 * already in a world keeps its armour; "jh87" and "scout" are accepted as well.
 */
public enum YautjaArmorVariant {

    /** JH87 - the classic Jungle Hunter set. */
    REGULAR("jh87", "yautja_jungle_armor"),
    /** Scout - was "alt1". */
    ALT1("scout", "yautja_scout_armor"),
    HEAVY("heavy", "yautja_heavy_armor"),
    SCAR("scar", "yautja_scar_armor"),
    CELTIC("celtic", "yautja_celtic_armor"),
    CHOPPER("chopper", "yautja_chopper_armor"),
    ELITE("elite", "yautja_elite_armor"),
    BRAWLER("brawler", "yautja_brawler_armor"),
    BULK("bulk", "yautja_bulk_armor"),
    ELDER("elder", "yautja_elder_armor"),
    TEMPLEGUARD("templeguard", "yautja_templeguard_armor"),
    BRUTE_LEADER("brute_leader", "yautja_brute_leader_armor"),
    ISOLATED("isolated", "yautja_isolated_armor"),
    ANCIENT("ancient", "yautja_ancient_armor"),
    WOLF("wolf", "yautja_wolf_armor");

    private static final YautjaArmorVariant[] VALUES = values();

    private final String displayId;

    private final String texture;

    YautjaArmorVariant(String displayId, String texture) {
        this.displayId = displayId;
        this.texture = texture;
    }

    /** The saved name. ⚠ "regular" and "alt1" stay as they were so old saves read back unchanged. */
    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The team's name for the set (JH87 is "jh87", Scout is "scout"). */
    public String displayId() {
        return displayId;
    }

    /** {@return the texture file name under textures/entity, without .png} */
    public String texture() {
        return texture;
    }

    public static YautjaArmorVariant byName(String name) {
        for (var variant : VALUES) {
            if (variant.serializedName().equalsIgnoreCase(name) || variant.displayId.equalsIgnoreCase(name)) {
                return variant;
            }
        }

        return REGULAR;
    }
}
