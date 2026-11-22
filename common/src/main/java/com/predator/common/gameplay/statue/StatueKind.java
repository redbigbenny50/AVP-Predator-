package com.predator.common.gameplay.statue;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Nov 8 - the Mason's 40 statues, exactly as approved in the concept renders (Nov 7): ten yautja, four busts, three
 * worshippers, four xenomorph prey and nineteen vanilla mobs. Stone only; the five that hold a weapon have it carved as
 * a stone, iron or gold replica ([stated] "weapons held by statues can be gold or iron replicas; the statue holding
 * them stays stone"), picked with the Mason Table's toggle.
 * <p>
 * Generated from the statue exporter, which rebuilt each approved render as an AzureLib model: the pose is baked into
 * the bones, and the parts drawn at another scale (the combi-sticks, the queen's head, the facehugger, the parrot, the
 * elder guardian) sit under one scale bone each, listed here - so no cube in any statue has a decimal size.
 * <p>
 * Each statue carries its plinth width (1 for a 1x1 plinth, 2 for a 2x2 base) and its height in blocks (the model's
 * top, rounded up).
 */
public enum StatueKind {

    GUARDIAN_STATUE("guardian_statue", 0, "GUARDIAN", 1, 3, true, "gScale1", 0.62F),
    ROARING_STATUE("roaring_statue", 0, "ROARING", 1, 3, false),
    KNEELING_STATUE("kneeling_statue", 0, "KNEELING", 1, 3, true, "gScale1", 0.62F),
    BATTLEAXE_HUNTER_STATUE("battleaxe_hunter_statue", 0, "AXE HUNTER", 1, 3, true, "gScale1", 0.9045F),
    ARCHER_STATUE("archer_statue", 0, "ARCHER", 1, 3, true),
    SENTINEL_STATUE("sentinel_statue", 0, "SENTINEL", 1, 3, false),
    TROPHY_BEARER_STATUE("trophy_bearer_statue", 0, "TROPHY", 1, 4, false),
    SPEAR_THROWER_STATUE("spear_thrower_statue", 0, "THROWER", 1, 4, true, "gScale1", 0.62F),
    ELDER_STATUE("elder_statue", 0, "ELDER", 1, 3, false),
    CASTER_HUNTER_STATUE("caster_hunter_statue", 0, "CASTER", 1, 3, false),
    BIOMASK_BUST("biomask_bust", 1, "BIOMASK", 1, 2, false),
    UNMASKED_BUST("unmasked_bust", 1, "UNMASKED", 1, 2, false),
    ELDER_BUST("elder_bust", 1, "ELDER BUST", 1, 2, false),
    CHAMPION_BUST("champion_bust", 1, "CHAMPION", 1, 3, false),
    CHOSEN_STATUE("chosen_statue", 2, "THE CHOSEN", 1, 3, false),
    SHAMAN_STATUE("shaman_statue", 2, "SHAMAN", 1, 3, false),
    WORSHIPPER_WARRIOR_STATUE("worshipper_warrior_statue", 2, "WARRIOR", 1, 3, false),
    XENO_WARRIOR_STATUE("xeno_warrior_statue", 3, "WARRIOR", 2, 4, false),
    XENO_DRONE_STATUE("xeno_drone_statue", 3, "DRONE", 2, 4, false),
    QUEEN_BUST("queen_bust", 3, "QUEEN BUST", 1, 3, false, "gScale1", 0.55F),
    FACEHUGGER_IDOL("facehugger_idol", 3, "FACEHUGGER", 1, 2, false, "gScale1", 1.5F),
    CREEPER_STATUE("creeper_statue", 4, "CREEPER", 1, 2, false),
    ZOMBIE_STATUE("zombie_statue", 4, "ZOMBIE", 1, 3, false),
    SKELETON_STATUE("skeleton_statue", 4, "SKELETON", 1, 3, false),
    SPIDER_STATUE("spider_statue", 4, "SPIDER", 1, 1, false),
    ENDERMAN_STATUE("enderman_statue", 4, "ENDERMAN", 1, 4, false),
    PILLAGER_STATUE("pillager_statue", 4, "PILLAGER", 1, 3, false),
    VINDICATOR_STATUE("vindicator_statue", 4, "VINDICATOR", 1, 3, false),
    RAVAGER_STATUE("ravager_statue", 4, "RAVAGER", 2, 3, false),
    PIGLIN_BRUTE_STATUE("piglin_brute_statue", 4, "BRUTE", 1, 3, false),
    IRON_GOLEM_STATUE("iron_golem_statue", 4, "IRON GOLEM", 2, 3, false),
    WARDEN_STATUE("warden_statue", 4, "WARDEN", 2, 4, false),
    WITHER_BUST("wither_bust", 4, "WITHER", 2, 2, false),
    ELDER_GUARDIAN_STATUE("elder_guardian_statue", 4, "ELDER GUARD", 2, 3, false, "gScale1", 1.6F),
    POLAR_BEAR_STATUE("polar_bear_statue", 4, "POLAR BEAR", 2, 2, false),
    OCELOT_STATUE("ocelot_statue", 4, "OCELOT", 1, 1, false),
    PARROT_STATUE("parrot_statue", 4, "PARROT", 1, 3, false, "gScale1", 2.0F),
    PANDA_STATUE("panda_statue", 4, "PANDA", 2, 2, false),
    WOLF_STATUE("wolf_statue", 4, "WOLF", 1, 2, false),
    VILLAGER_STATUE("villager_statue", 4, "VILLAGER", 1, 3, false);

    public static final String[] SETS = { "YAUTJA", "BUSTS", "WORSHIPPERS", "XENOMORPHS", "MOBS" };

    private final String id;

    private final int set;

    private final String label;

    private final int width;

    private final int height;

    private final boolean replicas;

    private final Map<String, Float> scales = new LinkedHashMap<>();

    StatueKind(String id, int set, String label, int width, int height, boolean replicas, Object... scales) {
        this.id = id;
        this.set = set;
        this.label = label;
        this.width = width;
        this.height = height;
        this.replicas = replicas;

        for (int i = 0; i + 1 < scales.length; i += 2) {
            this.scales.put((String) scales[i], (Float) scales[i + 1]);
        }
    }

    public String id() {
        return id;
    }

    /** Index into {@link #SETS}. */
    public int set() {
        return set;
    }

    /** The Mason screen's label - it fits beside the footprint in the vanilla font (measured). */
    public String label() {
        return label;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** Whether it holds a weapon carved as a stone, iron or gold replica. */
    public boolean replicas() {
        return replicas;
    }

    /** Bones drawn at another scale, by name. */
    public Map<String, Float> scales() {
        return scales;
    }

    /** {@return "1X1X3" / "2X2X4"} */
    public String footprint() {
        return width + "X" + width + "X" + height;
    }
}
