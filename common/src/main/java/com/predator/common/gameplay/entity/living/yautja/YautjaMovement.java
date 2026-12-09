package com.predator.common.gameplay.entity.living.yautja;

import com.blib.api.common.entity.v1.PlayerStatConstants;

/**
 * How fast a yautja moves and how fast its leg clips play. The gameplay speeds are authoritative; the Molang-driven
 * walk and run clips do not match them natively, so they play at {@link #WALK_ANIMATION_SPEED} and
 * {@link #RUN_ANIMATION_SPEED}, chosen by eye. A speed and its playback rate are a pair: change one without the other
 * and the feet skate.
 */
public final class YautjaMovement {

    /** A player's walking pace, in blocks per second. */
    public static final float PLAYER_WALK_BLOCKS_PER_SECOND = 4.317F;

    /** Vanilla sprinting is 1.3x walking (not BLib's {@code BASE_SPRINT_SPEED}, which uses 1.15x). */
    public static final float PLAYER_SPRINT_BLOCKS_PER_SECOND = PLAYER_WALK_BLOCKS_PER_SECOND * 1.3F;

    /**
     * Walk speed as a fraction of a player's walk: 1.0, the same pace. Tuned by eye against the animation (it has been
     * 0.85 and 1.2), so do not reset it from an old spec. {@link #WALK_ANIMATION_SPEED} was deliberately left
     * unchanged.
     */
    public static final float WALK_FRACTION_OF_PLAYER_WALK = 1.0F;

    /** The movement-speed attribute. Everything else is a modifier on top of it. */
    public static final float WALK_SPEED = PlayerStatConstants.BASE_WALK_SPEED * WALK_FRACTION_OF_PLAYER_WALK;

    /**
     * Chase speed as a multiplier on the walk. 1.4 is just above a sprinting player, so a sustained run catches them
     * (about 0.4 blocks/s faster); a sprint-jumping player still escapes, at a hunger cost.
     */
    public static final double CHASE_SPEED_MODIFIER = 1.4;

    /**
     * Walk playback rate, chosen by eye in Blockbench. The clips use the anim time rather than {@code query.life_time},
     * so playback speed takes effect.
     */
    public static final double WALK_ANIMATION_SPEED = 1.8;

    /**
     * Run playback rate, paired with {@link #CHASE_SPEED_MODIFIER}: the run clip cycles twice as fast as the walk, so
     * {@code 1.8 x 1.4 / 2 = 1.26}. Move it with the chase speed or the run skates.
     */
    public static final double RUN_ANIMATION_SPEED = 1.26;

    /**
     * Playback for every body clip that is not distance-driven. Speed is a track property that stays set, so every body
     * command states its rate explicitly rather than inheriting a slowed roar's.
     */
    public static final double NORMAL_ANIMATION_SPEED = 1.0;

    /** Half speed: the roar read as too quick at its authored rate. */
    public static final double ROAR_ANIMATION_SPEED = 0.5;

    /**
     * Spear deploy and stow playback (they read too quick at full rate). Playback stays set on the attack track, so
     * every other attack clip must state its own rate.
     */
    public static final double SPEAR_DEPLOY_ANIMATION_SPEED = 0.8;

    /**
     * Converts the movement-speed attribute into blocks per tick, calibrated so BLib's {@code BASE_WALK_SPEED} (0.315)
     * matches a player's walk. Used for distance maths and the run/walk threshold.
     */
    private static final double ATTRIBUTE_TO_BLOCKS_PER_TICK = 0.685;

    /** Midway between walking and chasing. Above this the body is drawn running. */
    private static final double RUN_THRESHOLD_RATIO = (1.0 + CHASE_SPEED_MODIFIER) / 2.0;

    /** Below this the yautja counts as stationary. Small enough that a genuine amble still reads as walking. */
    private static final double MOVING_THRESHOLD_BLOCKS_PER_TICK = 0.004;

    private YautjaMovement() {
        throw new UnsupportedOperationException();
    }

    /** {@return how far this yautja actually travels per tick at a walk, in BLOCKS} */
    public static double walkBlocksPerTick(double movementSpeedAttribute) {
        return movementSpeedAttribute * ATTRIBUTE_TO_BLOCKS_PER_TICK;
    }

    /**
     * {@return how far this yautja actually travels per tick while chasing, in blocks} The raw attribute is not blocks
     * per tick, so distance maths must go through this.
     */
    public static double chaseBlocksPerTick(double movementSpeedAttribute) {
        return movementSpeedAttribute * ATTRIBUTE_TO_BLOCKS_PER_TICK * CHASE_SPEED_MODIFIER;
    }

    /** {@return blocks per tick this yautja has to be exceeding for the run clip to be the right one} */
    public static double runThresholdBlocksPerTick(double movementSpeedAttribute) {
        return movementSpeedAttribute * ATTRIBUTE_TO_BLOCKS_PER_TICK * RUN_THRESHOLD_RATIO;
    }

    public static double movingThresholdBlocksPerTick() {
        return MOVING_THRESHOLD_BLOCKS_PER_TICK;
    }
}
