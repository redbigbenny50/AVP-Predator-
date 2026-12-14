package com.predator.common.debug;

import com.blib.api.common.goap.v1.GOAPSensors;
import com.blib.api.common.goap.v1.GOAPUser;
import com.just.ai.goap.StateKey;
import com.predator.Predator;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.ai.YautjaSensors;
import com.predator.common.gameplay.entity.living.yautja.caster.PlasmaCaster;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Log lines for what a yautja is targeting, planning and pathing ({@link PredatorPathDebug} shows where; this says
 * why). Read-only: nothing here may retarget, request paths or write entity state. In a summary line, {@code chg}
 * counts target changes (climbing while one player is chased means churn), {@code goap} flags come from the GOAP world
 * state, {@code nav} is which navigator is live (stalk or pursuit), and {@code fails} counts consecutive path failures.
 */
public final class PredatorPathDiagnostics {

    /** Ticks between summary lines per entity (two seconds). */
    private static final int SUMMARY_INTERVAL_TICKS = 40;

    private static final String PREFIX = "[pathdiag] ";

    /** Per-entity counters. Weak keys, so an unloaded or dead yautja drops its entry. */
    private static final Map<Yautja, State> STATES = new WeakHashMap<>();

    private static boolean enabled;

    private PredatorPathDiagnostics() {
        throw new UnsupportedOperationException();
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;

        if (!value) {
            STATES.clear();
        }
    }

    // -----------------------------------------------------------------------------------------------------------
    // Events - logged the moment they happen, never throttled
    // -----------------------------------------------------------------------------------------------------------

    /**
     * Logged when the navigator gives up on a route. An event rather than a summary field, so failures retried between
     * two-second samples still show.
     */
    public static void onPathFailed(Yautja yautja, int failures) {
        if (!enabled) {
            return;
        }

        var navState = yautja.getPathNavigator().getState();

        Predator.LOGGER.info(
            "{}yautja {} | PATH FAILED n={} dest={} tgt={} pos={}",
            PREFIX,
            yautja.getId(),
            failures,
            describe(navState.getTargetPos()),
            describe(yautja.getTarget()),
            pos(yautja)
        );
    }

    /** The fall-back leap wanted to go but every bearing was blocked. */
    public static void onFallBackBlocked(Yautja yautja) {
        if (!enabled) {
            return;
        }

        Predator.LOGGER.info(
            "{}yautja {} | FALL BACK blocked (no clear bearing) tgt={} pos={}",
            PREFIX,
            yautja.getId(),
            describe(yautja.getTarget()),
            yautja.blockPosition()
        );
    }

    public static void onClimbRefused(Yautja yautja, String reason) {
        if (!enabled) {
            return;
        }

        var state = STATES.computeIfAbsent(yautja, key -> new State());

        // Once per reason per entity: this runs every tick and would otherwise bury the log.
        if (reason.equals(state.lastClimbRefusal)) {
            return;
        }

        state.lastClimbRefusal = reason;

        Predator.LOGGER.info(
            "{}yautja {} | CLIMB REFUSED reason={} tgt={} dy={} pos={}",
            PREFIX,
            yautja.getId(),
            reason,
            describe(yautja.getTarget()),
            yautja.getTarget() == null ? "-" : String.format("%.1f", yautja.getTarget().getY() - yautja.getY()),
            pos(yautja)
        );
    }

    /** Cleared when a climb actually starts, so the next refusal after a success is reported again. */
    public static void clearClimbRefusal(Yautja yautja) {
        var state = STATES.get(yautja);

        if (state != null) {
            state.lastClimbRefusal = null;
        }
    }

    public static void onJump(Yautja yautja, boolean running, int gapBlocks) {
        if (!enabled) {
            return;
        }

        Predator.LOGGER.info(
            "{}yautja {} | JUMP {} gap={} pos={}",
            PREFIX,
            yautja.getId(),
            running ? "running" : "standing",
            gapBlocks,
            pos(yautja)
        );
    }

    public static void onClimbAttach(Yautja yautja, int wallHeight) {
        if (!enabled) {
            return;
        }

        Predator.LOGGER.info("{}yautja {} | CLIMB attach wall={} pos={}", PREFIX, yautja.getId(), wallHeight, pos(yautja));
    }

    /** What a climb did about something in its way - closed a trapdoor, broke a block, or gave up. */
    public static void onClimbObstacle(Yautja yautja, String action, net.minecraft.core.BlockPos at) {
        if (!enabled) {
            return;
        }

        Predator.LOGGER.info("{}yautja {} | CLIMB {} at={} pos={}", PREFIX, yautja.getId(), action, describe(at), pos(yautja));
    }

    public static void onClimbDetach(Yautja yautja, String reason) {
        if (!enabled) {
            return;
        }

        Predator.LOGGER.info("{}yautja {} | CLIMB detach reason={} pos={}", PREFIX, yautja.getId(), reason, pos(yautja));
    }

    // -----------------------------------------------------------------------------------------------------------
    // Summary
    // -----------------------------------------------------------------------------------------------------------

    /** Called from the yautja's server tick. Returns at once when off. */
    public static void tick(Yautja yautja) {
        if (!enabled || yautja.level().isClientSide) {
            return;
        }

        // A debug tool must never take the server down: a failure while reporting is logged once and the tick's report
        // is skipped, never rethrown.
        try {
            tickReport(yautja);
        } catch (RuntimeException exception) {
            if (!reportFailureLogged) {
                reportFailureLogged = true;
                Predator.LOGGER.warn("[path-debug] report failed and was skipped (logged once): {}", exception.toString());
            }
        }
    }

    /** Set once the first report failure has been logged. */
    private static boolean reportFailureLogged;

    private static void tickReport(Yautja yautja) {
        var state = STATES.computeIfAbsent(yautja, key -> new State());
        var target = yautja.getTarget();

        // Target changes are logged the instant they happen; churn at tick resolution is invisible on a two-second
        // sample.
        var lastTarget = state.lastTarget == null ? null : state.lastTarget.get();
        if (target != lastTarget) {
            state.changes++;

            Predator.LOGGER.info(
                "{}yautja {} | TARGET -> {} (was {}) d={} los={}",
                PREFIX,
                yautja.getId(),
                describe(target),
                describe(lastTarget),
                target == null ? "-" : String.format("%.1f", yautja.distanceTo(target)),
                target == null ? "-" : (yautja.hasLineOfSight(target) ? "Y" : "N")
            );

            state.lastTarget = target == null ? null : new java.lang.ref.WeakReference<>(target);
        }

        var failures = yautja.getPathNavigator().getState().getConsecutiveFailures();

        if (failures > state.lastFailureCount) {
            onPathFailed(yautja, failures);
        }

        state.lastFailureCount = failures;

        if (yautja.tickCount - state.lastSummaryTick < SUMMARY_INTERVAL_TICKS) {
            return;
        }

        state.lastSummaryTick = yautja.tickCount;
        logSummary(yautja, state, target);
    }

    private static void logSummary(Yautja yautja, State state, @Nullable LivingEntity target) {
        var navigator = yautja.getPathNavigator();
        var navState = navigator.getState();
        var path = navState.getCurrentPath();
        var node = navState.getCurrentNode();

        Predator.LOGGER.info(
            "{}yautja {} | tgt={}{} los={} chg={} | goap hasTgt={} melee={} bored={} plan={} "
                + "| nav={} {} node={}/{} {} fails={} pend={} | dest={} | caster={} deploy={} | climb={} air={} | {}",
            PREFIX,
            yautja.getId(),
            describe(target),
            target == null ? "" : String.format("@%.1f", yautja.distanceTo(target)),
            target == null ? "-" : (yautja.hasLineOfSight(target) ? "Y" : "N"),
            state.changes,
            worldFlag(yautja, GOAPSensors.HAS_ATTACK_TARGET.key()),
            worldFlag(yautja, YautjaSensors.IS_TARGET_IN_MELEE_RANGE_KEY),
            worldFlag(yautja, YautjaSensors.IS_BORED_KEY),
            hasPlan(yautja),
            target != null ? "pursuit" : "stalk",
            navState.isNavigating() ? "NAVIGATING" : (navState.isDone() ? "DONE" : "IDLE"),
            path == null ? "-" : path.getCurrentNodeIndex(),
            path == null ? "-" : path.getNodeCount(),
            node == null ? "-" : node.getTerrainType(),
            navState.getConsecutiveFailures(),
            navState.isPathPending() ? "Y" : "N",
            // Where it is trying to go, so "walked to the wrong place" and "could not reach the right place" can be
            // told apart.
            describe(navState.getTargetPos()),
            yautja.getCasterState(),
            // Whether the honor rule currently allows the caster: answers "why will it not fire".
            PlasmaCaster.shouldDeploy(yautja) ? "Y" : "N",
            yautja.isClimbing() ? "Y" : "N",
            yautja.getAirborneTicks(),
            pos(yautja)
        );
    }

    /**
     * {@return the GOAP world state's own value for a key, or {@code ?} when it has not been sensed} Reads what the
     * agent already computed rather than re-running the sensor.
     */
    private static String worldFlag(Yautja yautja, StateKey<?> key) {
        var agent = agentOf(yautja);

        if (agent == null) {
            return "?";
        }

        // A plain map lookup, not getOrNull: on a SensingWorldState getOrNull tries to sense a missing key and logs "no
        // sensor exists for key". The world state is also null before the first sensing pass and between plans, so
        // guard it.
        var worldState = agent.getCurrentWorldState();

        if (worldState == null) {
            return "?";
        }

        var value = worldState.getMap().get(key);

        if (value == null) {
            return "?";
        }

        return Boolean.TRUE.equals(value) ? "Y" : "N";
    }

    private static String hasPlan(Yautja yautja) {
        var agent = agentOf(yautja);
        return agent == null ? "?" : (agent.hasPlan() ? "Y" : "N");
    }

    @SuppressWarnings("unchecked")
    private static com.just.ai.goap.@Nullable Agent<Yautja> agentOf(Yautja yautja) {
        var agent = ((GOAPUser<Yautja>) yautja).blib$getGOAPAgentOrNull();
        return agent == null ? null : (com.just.ai.goap.Agent<Yautja>) (Object) agent.getBackingAgent();
    }

    private static String describe(@Nullable net.minecraft.core.BlockPos pos) {
        return pos == null ? "-" : pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static String describe(@Nullable LivingEntity entity) {
        if (entity == null) {
            return "none";
        }

        return entity.getType().builtInRegistryHolder().key().location().getPath() + "#" + entity.getId();
    }

    private static String pos(Yautja yautja) {
        return yautja.getBlockX() + "," + yautja.getBlockY() + "," + yautja.getBlockZ();
    }

    private static final class State {

        // Weak: the target's level holds the yautja key, so a strong reference here would keep both alive.
        @Nullable
        private java.lang.ref.WeakReference<LivingEntity> lastTarget;

        private int changes;

        /**
         * Minus one interval so the first summary fires immediately. Not Integer.MIN_VALUE: {@code tickCount -
         * MIN_VALUE} overflows and the summary would never print.
         */
        private int lastSummaryTick = -SUMMARY_INTERVAL_TICKS;

        @Nullable
        private String lastClimbRefusal;

        private int lastFailureCount;
    }
}
