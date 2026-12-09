package com.predator.common.gameplay.entity.living.yautja.ai;

import com.blib.api.common.goap.v1.GOAPSensors;
import com.just.ai.goap.Agent;
import com.just.ai.goap.graph.Graph;
import com.just.ai.goap.plan.ReplanPolicies;
import com.predator.common.gameplay.entity.living.yautja.Yautja;

/**
 * The yautja's GOAP graph. BLib's {@code MixinLivingEntity_GOAPUser} gives every living entity an agent and ticks it
 * server-side, so a mob only implements {@code GOAPUser} and returns a graph. A key with no registered sensor logs "no
 * sensor exists for key" and silently never fires - that warning is the tell for dead behaviour here.
 */
public final class YautjaGOAP {

    public static final Graph<Yautja> GRAPH = Graph.<Yautja>builder()
        .apply(YautjaGOAP::addSensorsPackage)
        .apply(YautjaGOAP::addCombatPackage)
        .apply(YautjaGOAP::addIdlePackage)
        .build();

    /** Ground, fire and health sensors. */
    public static Graph.Builder<Yautja> addSensorsPackage(Graph.Builder<Yautja> builder) {
        return builder
            .addSensor(GOAPSensors.IS_ON_GROUND)
            .addSensor(GOAPSensors.IS_ON_FIRE)
            .addSensor(GOAPSensors.HEALTH_RATIO);
    }

    /**
     * Hunt and kill. BLib's compose sensors chain off {@link YautjaSensors#NEARBY_ATTACKABLE_TARGETS}, so that one list
     * is what makes "has a target" and "nearest target" exist.
     */
    public static Graph.Builder<Yautja> addCombatPackage(Graph.Builder<Yautja> builder) {
        return builder
            .addGoal(YautjaCombat.KILL_TARGET)
            .addAction(YautjaCombat.MOVE_TO_TARGET)
            .addAction(YautjaCombat.MELEE_ATTACK)
            .addSensor(YautjaSensors.NEARBY_ATTACKABLE_TARGETS)
            .addSensor(GOAPSensors.NEAREST_ATTACKABLE_TARGETS)
            .addSensor(GOAPSensors.NEAREST_ATTACKABLE_TARGET)
            .addSensor(GOAPSensors.HAS_ATTACK_TARGET)
            .addSensor(YautjaSensors.IS_TARGET_IN_MELEE_RANGE)
            // MOVE_TO_TARGET reads this, so it must be registered here.
            .addSensor(YautjaSensors.IS_HOLDING_RANGE);
    }

    /** Roam when there is nothing worth hunting. */
    public static Graph.Builder<Yautja> addIdlePackage(Graph.Builder<Yautja> builder) {
        return builder
            .addGoal(YautjaCombat.SATISFY_BOREDOM)
            .addAction(YautjaCombat.WANDER)
            .addSensor(YautjaSensors.IS_BORED);
    }

    /**
     * Replan when there is no active plan, every 20 ticks, on the tick it is hurt (so health and a new attacker are
     * read at once), and every 5 ticks while on fire. Keep this cheap: a replan that fires too often re-paths every
     * tick (avp_alien's idle wander once did so 28 times per tick).
     */
    public static Agent.Builder<Yautja> applyAgentProperties(Agent.Builder<Yautja> builder) {
        // No plan executor set: LivingEntityAgent already installs a ConcurrentPlanExecutor with BLib's
        // ActionMaskPlanResolver, and the caster depends on that mask-based concurrency.
        return builder
            .withReplanPolicy(
                ReplanPolicies.anyOf(
                    ReplanPolicies.ifNoActivePlans(),
                    ReplanPolicies.custom(context -> context.agent().getActor().tickCount % 20 == 0),
                    // hurtTime is set to hurtDuration on the hit and counts down, so this is true once per hit.
                    ReplanPolicies.custom(context -> {
                        var actor = context.agent().getActor();
                        return actor.hurtTime > 0 && actor.hurtTime == actor.hurtDuration;
                    }),
                    ReplanPolicies.custom(
                        context -> context.agent().getActor().isOnFire() && context.agent().getActor().tickCount % 5 == 0
                    )
                )
            );
    }

    private YautjaGOAP() {
        throw new UnsupportedOperationException();
    }
}
