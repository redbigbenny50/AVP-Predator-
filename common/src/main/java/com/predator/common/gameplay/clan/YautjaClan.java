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

    JUNGLE("Jungle Clan"),
    LOST("Lost Clan"),
    WARLORD("Warlord Clan"),
    RONIN("Ronin Clan"),
    PYRO("Pyro Clan"),
    PRIMAL("Primal Clan");

    private final String displayName;

    YautjaClan(String displayName) {
        this.displayName = displayName;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String displayName() {
        return displayName;
    }

    /** {@return the clan a yautja or worshipper belongs to, or null for anything else} All Jungle for now. */
    public static @Nullable YautjaClan of(@Nullable Entity entity) {
        return entity instanceof Yautja || entity instanceof WorshipperEntity ? JUNGLE : null;
    }

    public static @Nullable YautjaClan byId(String id) {
        for (var clan : values()) {
            if (clan.id().equals(id)) {
                return clan;
            }
        }

        return null;
    }
}
