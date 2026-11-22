package com.predator.common.gameplay.statue;

import java.util.Locale;

/** Nov 8 - what a statue's weapon is carved as. The statue itself is always stone. */
public enum StatueReplica {

    STONE,
    IRON,
    GOLD;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static StatueReplica byId(String id) {
        for (var replica : values()) {
            if (replica.id().equals(id)) {
                return replica;
            }
        }

        return IRON;
    }

    public static StatueReplica byIndex(int index) {
        var all = values();
        return index >= 0 && index < all.length ? all[index] : IRON;
    }
}
