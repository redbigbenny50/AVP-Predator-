package com.predator.common.gameplay.entity.living.yautja.ai;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * How a yautja closes on its prey with a ranged weapon in hand: a zig-zag, each leg {@link #ADVANCE} blocks closer and
 * {@link #SIDESTEP} blocks to the side, alternating sides, with the odd sideways hop. Within
 * {@link #MIN_SKIRMISH_DISTANCE} the ordinary chase takes over. Each leg point is held until reached, blocked or
 * {@link #MAX_LEG_TICKS} pass, so it plans one short path per leg rather than one per tick. Used only by
 * {@link YautjaCombat#MOVE_TO_TARGET}. Server side.
 */
public final class YautjaSkirmish {

    /** Blocks. Closer than this the weave stops and the straight chase finishes the job. */
    public static double MIN_SKIRMISH_DISTANCE = 6.0D;

    /** Blocks each leg gains toward the prey. */
    public static double ADVANCE = 4.0D;

    /** Blocks each leg swings out to the side. */
    public static double SIDESTEP = 3.5D;

    /** Ticks. A leg not finished by then is abandoned for the next one, so a stuck yautja still changes sides. */
    public static int MAX_LEG_TICKS = 50;

    /**
     * Speed multiplier while weaving: between the walk (1.0) and the full chase (1.4), so the bow still gets shots off.
     */
    public static double SKIRMISH_SPEED_MODIFIER = 1.2D;

    /** Ticks between sideways hops: at least this, plus up to {@link #HOP_JITTER_TICKS} more. */
    public static int MIN_HOP_TICKS = 40;

    public static int HOP_JITTER_TICKS = 50;

    /** The sideways shove a hop adds to vanilla's own jump. */
    public static double HOP_SIDE_PUSH = 0.32D;

    /** Blocks. A leg point whose ground is more than this far above or below the yautja is dropped for the next one. */
    private static final double MAX_LEG_HEIGHT_CHANGE = 4.0D;

    /** Weak keys: a yautja that dies or unloads mid-skirmish is forgotten. */
    private static final Map<Yautja, State> STATES = new WeakHashMap<>();

    private static final class State {

        /** +1 or -1: which side the current leg swings to. */
        int side = 1;

        @Nullable
        Vec3 leg;

        int legStartedTick;

        int nextHopTick;
    }

    private YautjaSkirmish() {
        throw new UnsupportedOperationException();
    }

    /** {@return whether the yautja should weave toward this prey rather than chase straight at it} */
    public static boolean shouldSkirmish(Yautja yautja, LivingEntity prey) {
        return yautja.isRangedWeaponInHand()
            && yautja.distanceTo(prey) > MIN_SKIRMISH_DISTANCE
            // The sensing cache, not hasLineOfSight(): one raycast per target per tick, and this runs every chase tick.
            && yautja.getSensing().hasLineOfSight(prey)
            && !yautja.isInWater();
    }

    /**
     * {@return the point the yautja should be walking to this tick} Keeps the current leg until it is reached
     * ({@code legReached}) or runs too long, then swings to the other side.
     */
    public static Vec3 legTarget(Yautja yautja, LivingEntity prey, boolean legReached) {
        var state = STATES.computeIfAbsent(yautja, y -> new State());

        if (
            state.leg == null || legReached || yautja.tickCount - state.legStartedTick > MAX_LEG_TICKS
                || state.leg.distanceToSqr(prey.position()) > yautja.distanceToSqr(prey) + 4.0D
        ) {
            if (state.leg != null) {
                state.side = -state.side;
            }

            state.leg = pickLeg(yautja, prey, state.side);
            state.legStartedTick = yautja.tickCount;
        }

        return state.leg;
    }

    /** The current leg could not be pathed to: swing to the other side next tick. */
    public static void legBlocked(Yautja yautja) {
        var state = STATES.get(yautja);

        if (state != null) {
            state.side = -state.side;
            state.leg = null;
        }
    }

    /**
     * Hops sideways now and then while weaving, only from the ground and out of water, toward the side the current leg
     * is already swinging.
     */
    public static void maybeHop(Yautja yautja, LivingEntity prey) {
        var state = STATES.get(yautja);

        if (state == null || !yautja.onGround() || yautja.isInWater() || yautja.tickCount < state.nextHopTick) {
            return;
        }

        state.nextHopTick = yautja.tickCount + MIN_HOP_TICKS + yautja.getRandom().nextInt(HOP_JITTER_TICKS + 1);

        var direction = sideways(yautja, prey).scale(state.side);
        var side = direction.scale(HOP_SIDE_PUSH);

        yautja.getJumpControl().jump();
        yautja.setDeltaMovement(yautja.getDeltaMovement().add(side.x, 0.0D, side.z));

        // Side hops play dodge.left or dodge.right for the side it hops to. Animation only: no dodge cooldown is spent.
        yautja.startEvade(com.predator.common.gameplay.entity.living.yautja.YautjaDodge.sideOf(yautja, direction));
    }

    private static Vec3 pickLeg(Yautja yautja, LivingEntity prey, int side) {
        var toPrey = new Vec3(prey.getX() - yautja.getX(), 0.0D, prey.getZ() - yautja.getZ());
        var distance = toPrey.length();

        if (distance < 1.0E-3D) {
            return prey.position();
        }

        // Never advance past the point where the weave hands over to the straight chase.
        var advance = Math.min(ADVANCE, Math.max(0.0D, distance - MIN_SKIRMISH_DISTANCE + 1.0D));
        var forward = toPrey.scale(1.0D / distance);
        var lateral = new Vec3(-forward.z, 0.0D, forward.x).scale(side * SIDESTEP);
        var x = yautja.getX() + forward.x * advance + lateral.x;
        var z = yautja.getZ() + forward.z * advance + lateral.z;

        // Stand the point on the ground; in a cave or under a canopy the heightmap is far above, so fall back to the
        // yautja's own height and let the pathfinder find the floor.
        var ground = yautja.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        var y = Math.abs(ground - yautja.getY()) <= MAX_LEG_HEIGHT_CHANGE ? ground : yautja.getY();

        return new Vec3(x, y, z);
    }

    /** {@return the unit vector square to the line from the yautja to its prey, on the level} */
    private static Vec3 sideways(Yautja yautja, LivingEntity prey) {
        var toPrey = new Vec3(prey.getX() - yautja.getX(), 0.0D, prey.getZ() - yautja.getZ());
        var length = toPrey.length();

        return length < 1.0E-3D ? Vec3.ZERO : new Vec3(-toPrey.z / length, 0.0D, toPrey.x / length);
    }
}
