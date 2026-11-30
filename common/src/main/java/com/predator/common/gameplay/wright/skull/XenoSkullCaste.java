package com.predator.common.gameplay.wright.skull;

import java.util.Locale;

/**
 * The fifteen xenomorph skull trophies, one per avp_alien caste (every strain cooks into its caste's skull; boiler
 * heads make a drone skull and burster heads a runner skull, so neither has its own).
 * <p>
 * Nov 29 - and the boss heads and trophies. [stated] "for the heads you cook them in a furnace to make them into
 * trophies. basically their skulls. the skulls should use the same display properties their heads do": the Warden,
 * Elder Guardian and Ravager Beast heads (the vanilla Ravager, named so it does not clash with the xenomorph Ravager),
 * their trophies, the Ender Dragon trophy (cooked from the vanilla Dragon Head) and the Wither trophy (the Wither drops
 * it directly). They share all of the xeno skull machinery - floor and wall blocks, the one item, the block entity and
 * its renderer - so they are entries here. Their models are his .bbmodels, converted unchanged apart from the z-fight
 * fix on two jaws; {@link Kind} names the blocks and says which can be worn and which mount on a stand.
 * </p>
 * <p>
 * Each skull is that caste's own head model, unchanged in shape, size and position, re-centred so its lowest point sits
 * on y=0 and its footprint is centred on the block. {@code back} is how far it reaches behind its centre and
 * {@code height} how tall it stands, both in model pixels, measured from the shipped geo as the game draws it.
 */
public enum XenoSkullCaste {

    RUNNER("runner", "Runner", TrophyStandSize.SMALL, 7.95F, 10.14F),
    DRONE("drone", "Drone", TrophyStandSize.SMALL, 7.95F, 10.14F),
    WARRIOR("warrior", "Warrior", TrophyStandSize.SMALL, 8.75F, 12.34F),
    PROWLER("prowler", "Prowler", TrophyStandSize.SMALL, 7.83F, 11.27F),
    SPITTER("spitter", "Spitter", TrophyStandSize.SMALL, 9.0F, 12.31F),
    CARRIER("carrier", "Carrier", TrophyStandSize.SMALL, 12.25F, 13.17F),
    RAVAGER("ravager", "Ravager", TrophyStandSize.MEDIUM, 11.35F, 18.88F),
    RAZOR_CLAW("razor_claw", "Razor Claw", TrophyStandSize.MEDIUM, 13.05F, 20.42F),
    PRAETORIAN("praetorian", "Praetorian", TrophyStandSize.MEDIUM, 14.54F, 20.9F),
    CRUSHER("crusher", "Crusher", TrophyStandSize.MEDIUM, 12.61F, 26.49F),
    CHRYSALIS("chrysalis", "Chrysalis", TrophyStandSize.MEDIUM, 17.02F, 19.26F),
    PREDALIEN("predalien", "Predalien", TrophyStandSize.MEDIUM, 15.08F, 21.54F),
    HARBINGER("harbinger", "Harbinger", TrophyStandSize.LARGE, 19.72F, 46.4F),
    // [stated] Nov 8 - the empress outranks the queen, so her skull must be the bigger one: queen 90%, empress 115%.
    QUEEN("queen", "Queen", TrophyStandSize.LARGE, 31.09F, 47.9F, 0.9F),
    EMPRESS("empress", "Empress", TrophyStandSize.LARGE, 36.59F, 39.23F, 1.15F),

    // Nov 29 - the boss heads (worn, placed, cooked) and trophies (placed, mounted, sold). back / height / lift are
    // measured from his .bbmodels: lift is how far the model reaches below its own base (the elder guardian's lower
    // spines, the ravager's snout), so a placed head sits on the block instead of sinking into it.
    WARDEN_HEAD("warden_head", "Warden Head", Kind.HEAD, null, 4.0F, 25.0F, 0.0F),
    ELDER_GUARDIAN_HEAD("elder_guardian_head", "Elder Guardian Head", Kind.HEAD, null, 9.12F, 18.24F, 1.12F),
    RAVAGER_BEAST_HEAD("ravager_beast_head", "Ravager Beast Head", Kind.HEAD, null, 8.1F, 24.6F, 1.0F),
    WARDEN_TROPHY("warden_trophy", "Warden Trophy", Kind.TROPHY, TrophyStandSize.MEDIUM, 4.0F, 16.0F, 0.0F),
    ELDER_GUARDIAN_TROPHY("elder_guardian_trophy", "Elder Guardian Trophy", Kind.TROPHY, TrophyStandSize.MEDIUM, 8.0F, 16.0F, 0.0F),
    RAVAGER_BEAST_TROPHY("ravager_beast_trophy", "Ravager Beast Trophy", Kind.TROPHY, TrophyStandSize.LARGE, 8.0F, 23.6F, 0.0F),
    ENDER_DRAGON_TROPHY("ender_dragon_trophy", "Ender Dragon Trophy", Kind.TROPHY, TrophyStandSize.LARGE, 8.0F, 20.0F, 0.0F),
    WITHER_TROPHY("wither_trophy", "Wither Trophy", Kind.TROPHY, TrophyStandSize.MEDIUM, 4.0F, 10.9F, 0.0F);

    /** Nov 29 - what an entry is: a xenomorph skull, a boss head, or a boss trophy. */
    public enum Kind {
        /** {@code <id>_skull} / {@code <id>_wall_skull}; model under {@code xeno_skull/}. */
        XENO_SKULL,
        /**
         * {@code <id>} / {@code <id>} with {@code _head} turned to {@code _wall_head}; worn like a mob head; never on a
         * stand.
         */
        HEAD,
        /** {@code <id>} / {@code <id>} with {@code _trophy} turned to {@code _wall_trophy}; mounts on a stand. */
        TROPHY
    }

    private final Kind kind;

    private final float lift;

    private final String id;

    private final String displayName;

    private final @org.jetbrains.annotations.Nullable TrophyStandSize standSize;

    private final float back;

    private final float height;

    private final float scale;

    XenoSkullCaste(String id, String displayName, TrophyStandSize standSize, float back, float height) {
        this(id, displayName, standSize, back, height, 1.0F);
    }

    XenoSkullCaste(String id, String displayName, TrophyStandSize standSize, float back, float height, float scale) {
        this(id, displayName, Kind.XENO_SKULL, standSize, back, height, scale, 0.0F);
    }

    XenoSkullCaste(
        String id,
        String displayName,
        Kind kind,
        @org.jetbrains.annotations.Nullable TrophyStandSize standSize,
        float back,
        float height,
        float lift
    ) {
        this(id, displayName, kind, standSize, back, height, 1.0F, lift);
    }

    XenoSkullCaste(
        String id,
        String displayName,
        Kind kind,
        @org.jetbrains.annotations.Nullable TrophyStandSize standSize,
        float back,
        float height,
        float scale,
        float lift
    ) {
        this.id = id;
        this.displayName = displayName;
        this.kind = kind;
        this.standSize = standSize;
        this.back = back;
        this.height = height;
        this.scale = scale;
        this.lift = lift;
    }

    public Kind kind() {
        return kind;
    }

    /** {@return whether this is a boss head, which can be worn and does not mount on a stand} */
    public boolean isHead() {
        return kind == Kind.HEAD;
    }

    /** {@return the floor block's and the item's registry path} */
    public String path() {
        return kind == Kind.XENO_SKULL ? id + "_skull" : id;
    }

    /** {@return the wall block's registry path} */
    public String wallPath() {
        return switch (kind) {
            case XENO_SKULL -> id + "_wall_skull";
            case HEAD -> id.replace("_head", "_wall_head");
            case TROPHY -> id.replace("_trophy", "_wall_trophy");
        };
    }

    /** {@return the model and texture name under geo/block and textures/block} */
    public String modelPath() {
        return (kind == Kind.XENO_SKULL ? "xeno_skull/" : "trophy/") + id;
    }

    /** {@return the English name, e.g. "Runner Skull" or "Warden Trophy"} */
    public String fullName() {
        return kind == Kind.XENO_SKULL ? displayName + " Skull" : displayName;
    }

    /**
     * {@return pixels a placed skull is raised so the part of its model below its base does not sink into the block}
     */
    public float lift() {
        return lift * scale;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    /** The only stand size this skull mounts on; null for a head, which never mounts. */
    public @org.jetbrains.annotations.Nullable TrophyStandSize standSize() {
        return standSize;
    }

    /** Pixels from the skull's centre to its back, for hanging it flush on a wall (at its drawn size). */
    public float back() {
        return back * scale;
    }

    /** Height in pixels (at its drawn size). */
    public float height() {
        return height * scale;
    }

    /** How much larger or smaller than its caste's head model the skull is drawn. */
    public float scale() {
        return scale;
    }

    public static XenoSkullCaste byId(String id) {
        for (var caste : values()) {
            if (caste.id.equals(id.toLowerCase(Locale.ROOT))) {
                return caste;
            }
        }

        return null;
    }
}
