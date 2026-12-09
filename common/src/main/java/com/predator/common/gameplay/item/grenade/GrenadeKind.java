package com.predator.common.gameplay.item.grenade;

/**
 * The five yautja grenades: {@link #EXPLOSIVE} (a TNT-sized blast), {@link #FIRE} (half the blast plus spreading fire),
 * {@link #STICKY} (sticks to a block or mob, TNT-sized blast after three seconds), {@link #FREEZE} (half the blast plus
 * ice for about ten seconds) and {@link #IRRADIATED} (avp_human's: a larger blast plus a radiation cloud).
 */
public enum GrenadeKind {

    EXPLOSIVE("explosive"),
    FIRE("fire"),
    STICKY("sticky"),
    FREEZE("freeze"),
    IRRADIATED("irradiated");

    private final String id;

    GrenadeKind(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static GrenadeKind byId(String id) {
        for (var kind : values()) {
            if (kind.id.equals(id)) {
                return kind;
            }
        }

        return EXPLOSIVE;
    }
}
