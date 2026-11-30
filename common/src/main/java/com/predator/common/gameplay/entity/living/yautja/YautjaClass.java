package com.predator.common.gameplay.entity.living.yautja;

import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What KIND of yautja this is: its rank (tier), the bodies it may have, and the skins and armour sets it may roll.
 * <p>
 * Nov 23 - [stated] from the team's TEXTURE_DISTRIBUTION.txt:
 * <ul>
 * <li>Unblooded - Jungle body, Youngblood skin, Scar / Celtic / Chopper armour.</li>
 * <li>Youngblood - Brute body, Youngblood skin, Scar / Celtic / Chopper. [stated] "unblooded are basic jungle and then
 * have beefed up a bit. which is why youngblood is brute."</li>
 * <li>Blooded - Jungle or Brute, Jungle / Brush / Tiger skin, JH87 / Scout / Heavy.</li>
 * <li>Elite - Jungle or Brute, the Blooded skins, Elite / Brawler / Bulk.</li>
 * <li>Elder - Elder body, Elder / Elder Striped / Greyback, Elder / Templeguard.</li>
 * <li>Clan Leader - Brute Leader body, Leader / Striped Leader, Brute Leader / Isolated.</li>
 * <li>Ancient - Ancient body, Ancient / Ancient Striped, Ancient armour. [stated] "ancient and clan leader are same
 * tier", so it uses the Clan Leader stats.</li>
 * <li>CHAMPIONS - named yautja with their own spawn eggs. [stated] "champions have a 15% bonus to their tier". The
 * first is the Wolf, an Elite.</li>
 * </ul>
 * <p>
 * ⚠ A natural spawn is a Youngblood 75% of the time and a Blooded otherwise ([stated] Nov 23, Yautja#finalizeSpawn).
 * The other classes come from their spawn eggs (also on a monster spawner), from {@code /summon ...
 * {SpawnClass:"elder"}}, and from the hunt, which places a tier deliberately.
 */
public enum YautjaClass {

    UNBLOODED(
        YautjaTier.UNBLOODED, false, List.of(YautjaBody.JUNGLE), List.of(YautjaVariant.YOUNGBLOOD), List.of(
            YautjaArmorVariant.SCAR,
            YautjaArmorVariant.CELTIC,
            YautjaArmorVariant.CHOPPER
        )
    ),
    YOUNGBLOOD(
        YautjaTier.YOUNGBLOOD, false, List.of(YautjaBody.BRUTE), List.of(YautjaVariant.YOUNGBLOOD), List.of(
            YautjaArmorVariant.SCAR,
            YautjaArmorVariant.CELTIC,
            YautjaArmorVariant.CHOPPER
        )
    ),
    BLOODED(
        YautjaTier.BLOODED, false, List.of(YautjaBody.JUNGLE, YautjaBody.BRUTE), List.of(
            YautjaVariant.NORMAL,
            YautjaVariant.BRUSH,
            YautjaVariant.TIGER
        ), List.of(YautjaArmorVariant.REGULAR, YautjaArmorVariant.ALT1, YautjaArmorVariant.HEAVY)
    ),
    ELITE(
        YautjaTier.ELITE, false, List.of(YautjaBody.JUNGLE, YautjaBody.BRUTE), List.of(
            YautjaVariant.NORMAL,
            YautjaVariant.BRUSH,
            YautjaVariant.TIGER
        ), List.of(YautjaArmorVariant.ELITE, YautjaArmorVariant.BRAWLER, YautjaArmorVariant.BULK)
    ),
    ELDER(
        YautjaTier.ELDER, false, List.of(YautjaBody.ELDER), List.of(
            YautjaVariant.ELDER,
            YautjaVariant.ELDER_STRIPED,
            YautjaVariant.GREYBACK
        ), List.of(YautjaArmorVariant.ELDER, YautjaArmorVariant.TEMPLEGUARD)
    ),
    CLAN_LEADER(
        YautjaTier.CLAN_LEADER, false, List.of(YautjaBody.BRUTE_LEADER), List.of(YautjaVariant.LEADER, YautjaVariant.LEADER_STRIPED), List
            .of(YautjaArmorVariant.BRUTE_LEADER, YautjaArmorVariant.ISOLATED)
    ),
    ANCIENT(
        YautjaTier.CLAN_LEADER, false, List.of(YautjaBody.ANCIENT), List.of(YautjaVariant.ANCIENT, YautjaVariant.ANCIENT_STRIPED), List.of(
            YautjaArmorVariant.ANCIENT
        )
    ),
    /**
     * The first Champion. [stated] "wolf is an elite tier and champions have a 15% bonus to their tier also wolf has an
     * increased drop rate for the caster" - then: the drop is GUARANTEED, and it is a special named caster that does
     * 50% more damage to xenomorphs (avp_alien, Gigeresque and Ovomorphosis) with half the charging time.
     */
    WOLF(
        YautjaTier.ELITE, true, List.of(YautjaBody.WOLF), List.of(YautjaVariant.WOLF), List.of(YautjaArmorVariant.WOLF)
    );

    /** ⚠ What a natural spawn, the classic spawn egg and a plain /summon produce. */
    public static final YautjaClass DEFAULT = BLOODED;

    private static final YautjaClass[] VALUES = values();

    private final YautjaTier tier;

    private final boolean champion;

    private final List<YautjaBody> bodies;

    private final List<YautjaVariant> skins;

    private final List<YautjaArmorVariant> armors;

    YautjaClass(
        YautjaTier tier,
        boolean champion,
        List<YautjaBody> bodies,
        List<YautjaVariant> skins,
        List<YautjaArmorVariant> armors
    ) {
        this.tier = tier;
        this.champion = champion;
        this.bodies = bodies;
        this.skins = skins;
        this.armors = armors;
    }

    public YautjaTier tier() {
        return tier;
    }

    /** A named Champion: its tier's stats plus the champion bonus (see YautjaTierConfig#championBonus). */
    public boolean isChampion() {
        return champion;
    }

    public List<YautjaBody> bodies() {
        return bodies;
    }

    public List<YautjaVariant> skins() {
        return skins;
    }

    public List<YautjaArmorVariant> armors() {
        return armors;
    }

    public YautjaBody randomBody(RandomSource random) {
        return bodies.get(random.nextInt(bodies.size()));
    }

    public YautjaVariant randomSkin(RandomSource random) {
        return skins.get(random.nextInt(skins.size()));
    }

    public YautjaArmorVariant randomArmor(RandomSource random) {
        return armors.get(random.nextInt(armors.size()));
    }

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** {@return the lang key for this class's name, e.g. entity.avp_predator.yautja_jungle.elder} */
    public String translationKey() {
        return "entity.avp_predator.yautja_jungle." + serializedName();
    }

    public static YautjaClass byName(String name) {
        for (var yautjaClass : VALUES) {
            if (yautjaClass.serializedName().equalsIgnoreCase(name)) {
                return yautjaClass;
            }
        }

        return DEFAULT;
    }

    /**
     * {@return true if the name is a real class - an unknown SpawnClass is ignored rather than turning into Blooded}
     */
    public static boolean exists(String name) {
        for (var yautjaClass : VALUES) {
            if (yautjaClass.serializedName().equalsIgnoreCase(name)) {
                return true;
            }
        }

        return false;
    }

    /**
     * The first class of a tier - for a yautja saved before classes existed, so a Hunter saved as an Elder comes back
     * named an Elder. ⚠ Only its NAME follows; its body and skin stay the ones it was saved with.
     */
    public static YautjaClass firstForTier(YautjaTier tier) {
        for (var yautjaClass : VALUES) {
            if (yautjaClass.tier == tier && !yautjaClass.champion) {
                return yautjaClass;
            }
        }

        return DEFAULT;
    }

    /**
     * A class for a tier the hunt has chosen. ⚠ Never a Champion - Champions are named yautja placed on purpose, not
     * rolled. Clan Leader picks between the Brute Leader and the Ancient, since both are that tier.
     */
    public static YautjaClass randomForTier(YautjaTier tier, RandomSource random) {
        var matches = new ArrayList<YautjaClass>();

        for (var yautjaClass : VALUES) {
            if (yautjaClass.tier == tier && !yautjaClass.champion) {
                matches.add(yautjaClass);
            }
        }

        return matches.isEmpty() ? DEFAULT : matches.get(random.nextInt(matches.size()));
    }
}
