package com.predator.common.gameplay.entity.living.yautja.animation;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaMovement;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Which locomotion clip the body should be playing, derived on the client from synced state ({@code isClimbing} is a
 * synced flag; the rest is already on every client). Walk versus run comes from measured speed, not
 * {@code isAggressive()}, which nothing sets under GOAP.
 */
public enum YautjaBodyState {

    /** {@code idle}, 7.24s loop. */
    IDLE,

    /** {@code walk}, a strut, played back to match the ground speed rather than at its authored cadence. */
    WALK,

    /** {@code run}, the pursuit burst. */
    RUN,

    /** {@code swim}, 2.88s loop, with the body pitched to its travel direction by the animator. */
    SWIM,

    /** {@code evade.roll}, played once when it rolls clear of a blast or a swing. */
    DODGE,

    /** {@code roar}, played once when the mask breaks. */
    ROAR,

    /** {@code crawl}, 0.96s loop, squeezing through a gap too low to stand in. */
    CRAWL,

    /** {@code climb.normal}, scaling something with no one to catch. */
    CLIMB_SLOW,

    /** {@code climb.quick}, going up after prey or vaulting a lip. */
    CLIMB_FAST,

    /** {@code climb.idleleft} / {@code climb.idleright}, holding on, not climbing. */
    CLIMB_IDLE,

    /** {@code jump}, held through the arc. */
    JUMP,

    /** {@code land}, held briefly on touchdown. */
    LAND;

    /** Ticks of airtime before it counts as a jump, ignoring the short hops of ordinary walking. */
    private static final int AIRBORNE_TICKS_FOR_JUMP = 4;

    /** How long the landing pose holds after touchdown. Matches the 0.5s clip. */
    private static final int LANDING_TICKS = 10;

    /** Blocks per tick of rise below which a climber is holding rather than climbing. Climbing moves ~0.1+/tick. */
    private static final double CLIMB_IDLE_THRESHOLD = 0.02D;

    /**
     * {@return the clip this yautja should be playing right now}
     * <p>
     * In priority order: crawl, dodge, roar, climb, swim, jump, land, then ground locomotion by measured speed.
     */
    public static YautjaBodyState select(Yautja yautja) {
        // A crawling yautja's hitbox has already shrunk, so only climbing may override the crawl.
        if (yautja.isCrawling() && !yautja.isClimbing()) {
            return CRAWL;
        }

        // A dodge is reactive and interrupts anything below it, even a roar. The roar then holds the body for its clip.
        if (yautja.isDodging()) {
            return DODGE;
        }

        if (yautja.isRoaring()) {
            return ROAR;
        }

        if (yautja.isClimbing()) {
            // On the wall is not climbing it: judged by whether it actually rose this tick, from position, since mob
            // velocities are not synced to clients.
            if (Math.abs(yautja.getY() - yautja.yo) < CLIMB_IDLE_THRESHOLD && !yautja.isClimbVaulting()) {
                return CLIMB_IDLE;
            }

            // Chase-speed climbing (synced from YautjaClimb.ascend, as the target is server-only). A vault is always
            // the
            // fast clip; the slow one looks like drifting.
            return yautja.isClimbVaulting() || yautja.isClimbFast() ? CLIMB_FAST : CLIMB_SLOW;
        }

        // Set server-side in updateSwimming from isUnderWater, so wading a shallow river still walks.
        if (yautja.isSwimming()) {
            return SWIM;
        }

        if (yautja.getAirborneTicks() >= AIRBORNE_TICKS_FOR_JUMP) {
            return JUMP;
        }

        if (yautja.getTicksSinceLanding() < LANDING_TICKS) {
            return LAND;
        }

        // Horizontal only, so a fall never reads as a sprint.
        var dx = yautja.getX() - yautja.xo;
        var dz = yautja.getZ() - yautja.zo;
        var blocksPerTick = Math.sqrt(dx * dx + dz * dz);

        if (blocksPerTick <= YautjaMovement.movingThresholdBlocksPerTick()) {
            return IDLE;
        }

        var threshold = YautjaMovement.runThresholdBlocksPerTick(
            yautja.getAttributeValue(Attributes.MOVEMENT_SPEED)
        );

        return blocksPerTick >= threshold ? RUN : WALK;
    }
}
