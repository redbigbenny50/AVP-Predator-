package com.predator.common.gameplay.whip;

/**
 * Every number the whip uses, in one class. The whole weapon lives under {@code common.gameplay.whip} plus its client
 * renderers, registry lines, datagen entries and textures, so it can be removed cleanly. The grapple reaches half of
 * Chain of Souls' 64 blocks; the lash is a separate, much shorter number.
 */
public final class WhipTuning {

    private WhipTuning() {
        throw new UnsupportedOperationException();
    }

    // ------------------------------------------------------------------ the lash (left click)

    /** How far the tip reaches at full extension, blocks. */
    public static double LASH_REACH = 6.0D;

    /** How far the whip's sounds wander from their pitch, either way (0.12 is roughly two semitones). */
    public static float SOUND_PITCH_SPREAD = 0.12F;

    /**
     * Ticks the whole swing takes: out, snap, recoil. Must match vanilla's arm swing (six ticks unless hasted), or the
     * arm and cord read as separate motions.
     */
    public static int LASH_TICKS = 6;

    /** Fraction of the swing spent extending; the snap is here. The arm is furthest out about halfway through. */
    public static float LASH_SNAP_AT = 0.5F;

    /** Radius around the cord that counts as a hit, blocks. */
    public static double LASH_HIT_RADIUS = 0.7D;

    public static float LASH_DAMAGE = 6.0F;

    /** Extra damage at the tip: the crack is the fast part, so a full extension hits harder than a flick. */
    public static float LASH_TIP_BONUS = 3.0F;

    /** Ticks before it can be swung again. A swing inside the cooldown is dropped silently. */
    public static int LASH_COOLDOWN_TICKS = 10;

    /** How much wider the tip draws at the moment of the snap. */
    public static float TIP_FLARE = 2.6F;

    // ------------------------------------------------------------------ the grapple (fired from the gauntlet)

    /** Blocks. Half of Chain of Souls' 64. */
    public static double GRAPPLE_RANGE = 32.0D;

    /** How fast the hook flies out, blocks per tick (about 9 ticks to the full range). */
    public static float HOOK_SPEED = 3.6F;

    /**
     * Reel speed per block of remaining distance, blocks per tick. A speed, not an acceleration: the reel writes the
     * velocity rather than adding to it.
     */
    public static double REEL_STRENGTH = 0.14D;

    /** Hard cap on reel speed, blocks per tick. Roughly 16 blocks a second. */
    public static double REEL_MAX_SPEED = 0.8D;

    /** Floor, so the last metre does not crawl. */
    public static double REEL_MIN_SPEED = 0.18D;

    /** Crouching slows the reel to this fraction, so you can control the approach. */
    public static double REEL_CROUCH_SCALE = 0.45D;

    /** Within this distance of the anchor the reel stops and the ledge boost fires, blocks. Widened at speed. */
    public static double ARRIVAL_DISTANCE = 2.0D;

    /** Upward kick on arrival so you clear the lip and land on the block (roughly four blocks of lift). */
    public static double LEDGE_BOOST = 0.86D;

    /** Forward nudge with the boost, so you clear the face rather than sliding back down it. */
    public static double LEDGE_FORWARD = 0.34D;

    /** How hard a hooked mob is yanked toward the player. */
    public static double YANK_STRENGTH = 1.35D;

    /** Knockback resistance at or above which a mob is too heavy to yank and pulls you instead. */
    public static double YANK_RESIST_THRESHOLD = 0.6D;

    public static float HOOK_DAMAGE = 3.0F;

    /** Upward help while the reel presses you into a wall, blocks per tick: a level grapple otherwise just pins you. */
    public static double REEL_WALL_CLIMB = 0.32D;

    /** Ticks of fall-damage immunity after the grapple ends. */
    public static int FALL_GRACE_TICKS = 30;

    public static int GRAPPLE_COOLDOWN_TICKS = 10;
}
