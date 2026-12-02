package com.predator.common.gameplay.clan;

import com.predator.common.gameplay.entity.living.worshipper.WorshipperEntity;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Nov 29 - the yautja clans. [stated] "clans each have their own rep". Only the Jungle clan is in the game - every
 * yautja and every worshipper belongs to it - but all six keep their own reputation now, so a gain "with every clan" is
 * already there for each when the others arrive.
 */
public enum YautjaClan {

    JUNGLE("Jungle Clan", 1.0F, 1.0F, false),
    LOST("Lost Clan", 1.0F, 1.0F, false),
    WARLORD("Warlord Clan", 1.0F, 1.0F, false),
    RONIN("Ronin Clan", 1.0F, 1.0F, false),
    /**
     * [stated] Dec 1 - renamed from the Pyro Clan: "they dont dodge as much and are tanky so they absorb more damage.
     * they prefer melee weapons and fighting so will always opt to get in close." Then: "make it 15 also they wouldnt
     * use the whip its to girly for them they would use battleaxe, axe, and sword. they wouldnt use the plasma ones and
     * they would only use a smart disc or castor if they couldnt reach the enemy. they would probably use the net so
     * they could try to close the distance but they wouldnt use it when they are close up."
     * <p>
     * So: dodges come 2.5x less often, every hit that lands does 15% less, it never falls back, it carries a battleaxe,
     * axe or sword (never a plasma weapon, combistick or whip), its only ranged weapons are the smart disc and the
     * caster and both wait for prey it cannot reach, and it nets prey from range to close in. Saved reputation under
     * the old "pyro" id carries over.
     */
    MIDNIGHT("Midnight Clan", 2.5F, 0.85F, true, "pyro"),
    PRIMAL("Primal Clan", 1.0F, 1.0F, false);

    private final String displayName;

    private final float dodgeCooldownScale;

    private final float damageTaken;

    private final boolean closesIn;

    private final String[] legacyIds;

    YautjaClan(String displayName, float dodgeCooldownScale, float damageTaken, boolean closesIn, String... legacyIds) {
        this.displayName = displayName;
        this.dodgeCooldownScale = dodgeCooldownScale;
        this.damageTaken = damageTaken;
        this.closesIn = closesIn;
        this.legacyIds = legacyIds;
    }

    /** How much longer its dodge takes to come back (1 = normal; the Midnight wait 2.5x as long). */
    public float dodgeCooldownScale() {
        return dodgeCooldownScale;
    }

    /** The share of each landed hit it takes (1 = normal; the Midnight take 85%). */
    public float damageTaken() {
        return damageTaken;
    }

    /**
     * True for a clan that always closes to melee: no falling back, no whip, no bow, darts, shuriken or thrown spear,
     * grenades only to blast a way through, the caster and smart disc only for prey out of reach, and the net thrown
     * from range to pin prey while it closes in.
     */
    public boolean closesIn() {
        return closesIn;
    }

    /** Ids this clan was saved under before a rename. */
    public String[] legacyIds() {
        return legacyIds.clone();
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String displayName() {
        return displayName;
    }

    /** The entity tag that puts a yautja or worshipper in a clan: {@code avp_clan:midnight}. */
    public static final String TAG_PREFIX = "avp_clan:";

    /**
     * {@return the clan a yautja or worshipper belongs to, or null for anything else} Jungle unless it carries a clan
     * tag ({@code /summon avp_predator:yautja ~ ~ ~ {Tags:["avp_clan:midnight"]}}), so the other clans can be tried and
     * spawned before they have homes of their own.
     */
    public static @Nullable YautjaClan of(@Nullable Entity entity) {
        if (!(entity instanceof Yautja || entity instanceof WorshipperEntity)) {
            return null;
        }

        for (var tag : entity.getTags()) {
            if (tag.startsWith(TAG_PREFIX)) {
                var clan = byId(tag.substring(TAG_PREFIX.length()));

                if (clan != null) {
                    return clan;
                }
            }
        }

        return JUNGLE;
    }

    /** {@return the clan of a yautja, Jungle when it has none} Never null, for the combat rules. */
    public static YautjaClan ofYautja(Yautja yautja) {
        var clan = of(yautja);
        return clan == null ? JUNGLE : clan;
    }

    /** Finds a clan by its id, or by an id it was saved under before a rename ("pyro" is the Midnight Clan). */
    public static @Nullable YautjaClan byId(String id) {
        for (var clan : values()) {
            if (clan.id().equals(id)) {
                return clan;
            }

            for (var legacy : clan.legacyIds) {
                if (legacy.equals(id)) {
                    return clan;
                }
            }
        }

        return null;
    }
}
