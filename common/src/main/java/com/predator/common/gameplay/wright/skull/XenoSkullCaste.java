package com.predator.common.gameplay.wright.skull;

import java.util.Locale;

/**
 * The fifteen xenomorph skull trophies, one per avp_alien caste (every strain cooks into its caste's skull; boiler
 * heads make a drone skull and burster heads a runner skull, so neither has its own).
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
    EMPRESS("empress", "Empress", TrophyStandSize.LARGE, 36.59F, 39.23F, 1.15F);

    private final String id;

    private final String displayName;

    private final TrophyStandSize standSize;

    private final float back;

    private final float height;

    private final float scale;

    XenoSkullCaste(String id, String displayName, TrophyStandSize standSize, float back, float height) {
        this(id, displayName, standSize, back, height, 1.0F);
    }

    XenoSkullCaste(String id, String displayName, TrophyStandSize standSize, float back, float height, float scale) {
        this.id = id;
        this.displayName = displayName;
        this.standSize = standSize;
        this.back = back;
        this.height = height;
        this.scale = scale;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    /** The only stand size this skull mounts on. */
    public TrophyStandSize standSize() {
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
