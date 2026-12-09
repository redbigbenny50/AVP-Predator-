package com.predator.common.gameplay.entity.living.yautja.goal;

import com.predator.common.debug.PredatorPathDiagnostics;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaThreatAssessment;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * The fall-back: a backward dash (or a backpedal) to buy shooting room, then a hold so the ranged goals can use it.
 * {@code YautjaPlasmaCasterGoal} refuses targets inside {@code PlasmaCaster.DISENGAGE_RANGE} (7 blocks), so without
 * this a swarmed yautja would stand in the crowd not firing. It keeps facing the threat throughout.
 */
public class YautjaFallBackGoal extends Goal {

    // The leap is the dodge.back clip at 80% speed: the yautja is driven backwards between the clip's push-off and
    // landing frames, easing to a stop, over the 10 blocks the landing probe checks (past the caster's 7-block
    // cut-off).

    /**
     * Seconds into dodge.back as authored where it pushes off: the crouch bottoms out at 0.08, the body rises by 0.17.
     */
    private static final float DASH_PUSH_OFF = 0.17F;

    /** Seconds into dodge.back as authored where it lands: the second crouch, at 0.708. */
    private static final float DASH_LANDING = 0.708F;

    /** Only leap if the threat is this close; further than this the ranged goals already work. */
    public static double TRIGGER_RANGE = 6.0D;

    /** Ticks MOVE_TO_TARGET is suppressed after landing, so the caster gets its shot off. */
    public static int HOLD_TICKS = 50;

    /** Ticks before this goal may fire again. */
    public static int COOLDOWN_TICKS = 100;

    /** Shorter retry when terrain blocked every bearing; it may be clear again in a moment. */
    public static int BLOCKED_RETRY_TICKS = 20;

    /** Bearings tried, in degrees off straight-back, before giving up. */
    private static final float[] BEARING_SPREAD = { 0.0F, 25.0F, -25.0F, 50.0F, -50.0F };

    /*
     * Outnumbered (3+ fighting it within CROWD_RADIUS, one of them within SWARM_TRIGGER_RANGE) is a trigger on its own,
     * and it gives ground away from the middle of the group. Tiers that do not fall back when outnumbered (Elite and
     * up) backpedal instead, until the nearest is BACKPEDAL_CLEAR_RANGE away. Losing health fast makes every tier leap.
     */

    /** Outnumbered counts as a trigger once any of the crowd is this close. */
    public static double SWARM_TRIGGER_RANGE = 10.0D;

    /** A backpedal ends once the nearest of the crowd is at least this far away. */
    public static double BACKPEDAL_CLEAR_RANGE = 12.0D;

    /** Backpedal input, as vanilla's strafe "forwards" value (negative = backwards). */
    public static float BACKPEDAL_INPUT = -0.75F;

    private final Yautja yautja;

    private int holdUntil;

    private @Nullable LivingEntity threat;

    /** Where it is backing away from: the middle of the crowd, or the threat itself. */
    private @Nullable Vec3 awayFrom;

    private boolean backpedalling;

    public YautjaFallBackGoal(Yautja yautja) {
        this.yautja = yautja;
        // Move only: taking LOOK would fight the combat goals' facing, and JUMP would block the dodge roll.
        setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (yautja.level().isClientSide || yautja.tickCount < yautja.getNextFallBackTick() || !yautja.onGround()) {
            return false;
        }

        // The Midnight Clan always closes in: it never backs off.
        if (com.predator.common.gameplay.clan.YautjaClan.ofYautja(yautja).closesIn()) {
            return false;
        }

        var target = yautja.getTarget();

        if (target == null || !target.isAlive()) {
            return false;
        }

        var crowd = YautjaThreatAssessment.crowd(yautja);
        var outnumbered = crowd.size() >= YautjaThreatAssessment.CROWD_COUNT;
        var bleeding = YautjaThreatAssessment.isBleedingFast(yautja);
        var targetClose = yautja.distanceToSqr(target) <= TRIGGER_RANGE * TRIGGER_RANGE;
        var swarmed = outnumbered && nearestDistanceSqr(crowd) <= SWARM_TRIGGER_RANGE * SWARM_TRIGGER_RANGE;

        // Losing health fast: any tier leaps, with the threat close.
        // Outnumbered: the young leap, the hardened backpedal, from a group anywhere near.
        boolean leap;

        if (bleeding && targetClose) {
            leap = true;
        } else if (swarmed) {
            leap = yautja.getTier().fallsBackWhenOutnumbered();
        } else {
            return false;
        }

        // Retarget the weakest enemy to clear adds before refocusing on the bigger target.
        if (outnumbered) {
            var weakest = YautjaThreatAssessment.weakest(crowd);

            if (weakest != null && weakest != target && weakest.getHealth() < target.getHealth()) {
                yautja.setTarget(weakest);
                target = weakest;
            }
        }

        threat = target;
        awayFrom = swarmed ? centreOf(crowd) : target.position();
        backpedalling = !leap;
        return true;
    }

    private double nearestDistanceSqr(java.util.List<LivingEntity> crowd) {
        var nearest = Double.MAX_VALUE;

        for (var member : crowd) {
            nearest = Math.min(nearest, yautja.distanceToSqr(member));
        }

        return nearest;
    }

    private static Vec3 centreOf(java.util.List<LivingEntity> crowd) {
        var x = 0.0D;
        var y = 0.0D;
        var z = 0.0D;

        for (var member : crowd) {
            x += member.getX();
            y += member.getY();
            z += member.getZ();
        }

        var count = Math.max(1, crowd.size());

        return new Vec3(x / count, y / count, z / count);
    }

    @Override
    public boolean canContinueToUse() {
        // Mid-dash it carries on whatever happens to the threat: stopping would freeze it mid-clip.
        if (isDashing()) {
            return true;
        }

        if (threat == null || !threat.isAlive() || yautja.tickCount >= holdUntil) {
            return false;
        }

        // A backpedal stops once the group is far enough off; refreshed every tick (shared crowd cache).
        if (backpedalling) {
            var crowd = YautjaThreatAssessment.crowd(yautja);

            return !crowd.isEmpty()
                && nearestDistanceSqr(crowd) < BACKPEDAL_CLEAR_RANGE * BACKPEDAL_CLEAR_RANGE;
        }

        // End early once the distance is bought: past this the ranged goals work on their own.
        return yautja.distanceToSqr(threat) < TRIGGER_RANGE * TRIGGER_RANGE * 4.0D;
    }

    @Override
    public void start() {
        if (threat == null) {
            return;
        }

        var bearing = chooseBearing(threat);

        if (backpedalling) {
            // No leap: it walks backwards, facing the group, for up to HOLD_TICKS. The bearing check above still
            // decides
            // whether there is room behind it.
            if (bearing == null) {
                holdUntil = yautja.tickCount;
                yautja.setFallBackCooldown(BLOCKED_RETRY_TICKS);
                PredatorPathDiagnostics.onFallBackBlocked(yautja);
                return;
            }

            yautja.getNavigation().stop();

            // BLib's own navigator would otherwise keep steering it along its last path, overwriting the strafe.
            if (yautja instanceof com.blib.api.common.pathfinding.v1.navigator.PathNavigatorUser navigatorUser) {
                navigatorUser.getPathNavigator().stop();
            }

            holdUntil = yautja.tickCount + HOLD_TICKS;
            yautja.setFallBackCooldown(COOLDOWN_TICKS);
            yautja.setRangedHoldUntil(holdUntil);
            return;
        }

        if (bearing == null) {
            // Nowhere safe to land: no leap and no full cooldown, but a short retry so it does not probe a wall every
            // tick.
            holdUntil = yautja.tickCount;
            yautja.setFallBackCooldown(BLOCKED_RETRY_TICKS);
            PredatorPathDiagnostics.onFallBackBlocked(yautja);
            return;
        }

        // The dash: the clip, and the bearing tick() drives it along. Both navigators are stopped, or a path it was
        // following would steer it back toward what it is leaving.
        yautja.getNavigation().stop();

        if (yautja instanceof com.blib.api.common.pathfinding.v1.navigator.PathNavigatorUser navigatorUser) {
            navigatorUser.getPathNavigator().stop();
        }

        dashBearing = bearing;
        dashStartTick = yautja.tickCount;
        // Immune for the dash, like the sidestep and the roll.
        yautja.startEvade(com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip.BACK, true);
        yautja.getLookControl().setLookAt(threat, 60.0F, 60.0F);
        yautja.level().playSound(null, yautja.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.7F, 0.7F);
        com.predator.common.gameplay.entity.living.yautja.YautjaSounds.longJump(yautja);

        holdUntil = yautja.tickCount + HOLD_TICKS;
        yautja.setFallBackCooldown(COOLDOWN_TICKS);
        yautja.setRangedHoldUntil(holdUntil);
    }

    /**
     * Every tick: vanilla ticks a running goal only on alternate ticks unless asked, and the dash sets its speed each
     * tick.
     */
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        tickDash();

        if (threat != null) {
            // Facing the threat the whole way back.
            yautja.getLookControl().setLookAt(threat, 60.0F, 60.0F);
        }

        if (backpedalling && yautja.tickCount < holdUntil) {
            // Body faces the group so "backwards" is away from it; vanilla strafe input is relative to the body.
            if (awayFrom != null) {
                var dx = awayFrom.x - yautja.getX();
                var dz = awayFrom.z - yautja.getZ();
                var yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
                yautja.setYRot(yaw);
                yautja.setYBodyRot(yaw);
            }

            yautja.getMoveControl().strafe(BACKPEDAL_INPUT, 0.0F);
        }
    }

    /** The direction of the dash in progress, or null when there is none. */
    private @Nullable Vec3 dashBearing;

    private int dashStartTick;

    /**
     * {@return whether the dash is still running, push-off to the end of the clip} The goal is never ended mid-dash.
     */
    private boolean isDashing() {
        return dashBearing != null
            && yautja.tickCount - dashStartTick < com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip.BACK.ticks();
    }

    /**
     * Drives the dash. Between push-off and landing the speed falls linearly from twice the average to nothing,
     * covering FALL_BACK_DISTANCE as the clip lands. Horizontal only, so it follows the ground; a wall simply stops it.
     */
    private void tickDash() {
        if (dashBearing == null) {
            return;
        }

        var clip = com.predator.common.gameplay.entity.living.yautja.animation.YautjaEvadeClip.BACK;
        var elapsed = yautja.tickCount - dashStartTick;
        var pushOff = clip.tickAt(DASH_PUSH_OFF);
        var landing = clip.tickAt(DASH_LANDING);
        var window = Math.max(1, landing - pushOff);

        if (elapsed >= clip.ticks()) {
            dashBearing = null;
            return;
        }

        if (elapsed < pushOff || elapsed >= landing) {
            return;
        }

        var step = elapsed - pushOff;
        // Linear ease-out: the speeds 2d/w * (1 - i/w) for i = 0..w-1 sum to d * (w+1)/w - a hair over d, on purpose,
        // since ground friction takes a little off every tick.
        var speed = 2.0D * FALL_BACK_DISTANCE / window * (1.0D - (double) step / window);
        var motion = yautja.getDeltaMovement();

        yautja.setDeltaMovement(dashBearing.x * speed, motion.y, dashBearing.z * speed);
        yautja.hasImpulse = true;
    }

    @Override
    public void stop() {
        dashBearing = null;

        if (backpedalling) {
            // Clear the strafe input it was feeding, or the yautja keeps drifting backwards after the goal ends.
            yautja.getMoveControl().strafe(0.0F, 0.0F);
            yautja.setZza(0.0F);
            yautja.setXxa(0.0F);
        }

        threat = null;
        awayFrom = null;
        backpedalling = false;
        yautja.setRangedHoldUntil(yautja.tickCount);
    }

    /** {@return a unit direction away from the threat with a clear landing, or null} */
    private @Nullable Vec3 chooseBearing(LivingEntity target) {
        // Away from the middle of the group when swarmed, otherwise from the threat.
        return awayFrom != null
            ? clearBearingAwayFrom(yautja, awayFrom, FALL_BACK_DISTANCE)
            : clearBearingAway(yautja, target, FALL_BACK_DISTANCE);
    }

    /** How far the fall-back's own leap carries: the distance its landing is checked at. */
    private static final double FALL_BACK_DISTANCE = 10.0D;

    /**
     * {@return a unit direction AWAY from {@code threat} whose whole arc out to {@code distance} is clear and whose
     * landing is safe, or null} Shared by the fall-back (10 blocks) and the chain whip's mine combo (4 blocks), so both
     * leaps refuse the same walls, lava and pits.
     */
    public static @Nullable Vec3 clearBearingAway(Yautja yautja, LivingEntity threat, double distance) {
        return clearBearingAwayFrom(yautja, threat.position(), distance);
    }

    /** The same probe, away from any point (the middle of a crowd). */
    public static @Nullable Vec3 clearBearingAwayFrom(Yautja yautja, Vec3 from, double distance) {
        var away = yautja.position().subtract(from);
        var flat = new Vec3(away.x, 0.0D, away.z);

        if (flat.lengthSqr() < 1.0E-4D) {
            flat = Vec3.directionFromRotation(0.0F, yautja.getYRot() + 180.0F);
        }

        flat = flat.normalize();

        for (var spread : BEARING_SPREAD) {
            var candidate = spread == 0.0F ? flat : flat.yRot((float) Math.toRadians(spread));

            if (isLandingClear(yautja, candidate, distance)) {
                return candidate;
            }
        }

        return null;
    }

    /**
     * Probes the whole arc, not just the landing: a leap that clips a wall at head height dumps the yautja at the
     * attacker's feet. Also refuses lava and a drop that would hurt.
     */
    private static boolean isLandingClear(Yautja yautja, Vec3 direction, double distance) {
        var level = yautja.level();

        for (var step = 2; step <= distance; step += 2) {
            var probe = yautja.position().add(direction.scale(step));
            var head = BlockPos.containing(probe.x, probe.y + yautja.getEyeHeight(), probe.z);
            var feet = BlockPos.containing(probe.x, probe.y, probe.z);

            if (!level.getBlockState(head).isAir() || !level.getBlockState(feet).canBeReplaced()) {
                return false;
            }
        }

        var landing = yautja.position().add(direction.scale(distance));
        var groundSearch = BlockPos.containing(landing.x, landing.y, landing.z);

        for (var drop = 0; drop <= 6; drop++) {
            var below = groundSearch.below(drop);
            var state = level.getBlockState(below);

            if (state.is(Blocks.LAVA)) {
                return false;
            }

            if (!state.canBeReplaced()) {
                return true;
            }
        }

        // Nothing solid within six blocks below the landing: that is a pit, not a position.
        return false;
    }
}
