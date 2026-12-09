package com.predator.common.gameplay.entity.living.yautja.ai;

import com.blib.api.common.goap.v1.GOAPSensors;
import com.just.ai.goap.StateKey;
import com.just.ai.goap.sensor.Sensor;
import com.just.ai.goap.sensor.Sensors;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.util.YautjaAlienTruce;
import com.predator.common.gameplay.entity.living.yautja.util.YautjaPredicates;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * What a yautja knows about the world, as GOAP sees it. Sensors run on demand, once per tick. A key with no sensor logs
 * "no sensor exists for key" and its behaviour silently dies: check the log first if a yautja stands idle.
 */
public final class YautjaSensors {

    /**
     * The one thing this yautja is hunting: {@code Mob.getTarget()}, feeding BLib's
     * {@link GOAPSensors#NEARBY_ATTACKABLE_TARGETS_KEY} chain. Don't add a separate scan here: two target sources made
     * the yautja chase one mob while aiming at another. (The plasma caster's own target is deliberate.)
     */
    public static final Sensor.Mono<Yautja, List<LivingEntity>> NEARBY_ATTACKABLE_TARGETS = Sensors.map(
        GOAPSensors.NEARBY_ATTACKABLE_TARGETS_KEY,
        yautja -> {
            var target = yautja.getTarget();

            // The alien truce: a marine it was already fighting (or that a stray blow set it on) is let go.
            if (target != null && YautjaAlienTruce.spares(yautja, target)) {
                yautja.setTarget(null);
                target = null;
            }

            return target != null && target.isAlive() && YautjaPredicates.isValidTarget(yautja, target)
                ? List.<LivingEntity>of(target)
                : List.<LivingEntity>of();
        }
    );

    /** True once the target is close enough to swing at. Drives the switch from closing to killing. */
    public static final StateKey.Sensed<Boolean> IS_TARGET_IN_MELEE_RANGE_KEY =
        StateKey.sensed("yautja_is_target_in_melee_range");

    public static final Sensor<Yautja> IS_TARGET_IN_MELEE_RANGE = Sensors.compose(
        GOAPSensors.NEAREST_ATTACKABLE_TARGET.key(),
        IS_TARGET_IN_MELEE_RANGE_KEY,
        (yautja, target) -> target.isSome()
            && yautja.distanceToSqr(target.unwrap()) <= meleeReachSqr(yautja)
    );

    /** Whether the fall-back leap is holding it at range right now. See YautjaFallBackGoal. */
    public static final StateKey.Sensed<Boolean> IS_HOLDING_RANGE_KEY = StateKey.sensed("yautja_is_holding_range");

    public static final Sensor.Mono<Yautja, Boolean> IS_HOLDING_RANGE = Sensors.map(
        IS_HOLDING_RANGE_KEY,
        Yautja::isHoldingRange
    );

    /**
     * True with no target and the rest over. The rest half is needed: wandering can't give a target, so without it the
     * wander action's effect could never come true and the yautja would roam forever.
     */
    public static final StateKey.Sensed<Boolean> IS_BORED_KEY = StateKey.sensed("yautja_is_bored");

    public static final Sensor<Yautja> IS_BORED = Sensors.compose(
        GOAPSensors.HAS_ATTACK_TARGET.key(),
        IS_BORED_KEY,
        (yautja, hasTarget) -> !Boolean.TRUE.equals(hasTarget) && yautja.tickCount >= yautja.getRestUntilTick()
    );

    /**
     * {@return the squared distance at which this yautja can strike: twice its width plus one block, squared}
     * <p>
     * Shared by the attack action, this sensor and {@code YautjaDartGoal}'s minimum range, so melee and darts split at
     * one boundary.
     */
    public static double meleeReachSqr(Yautja yautja) {
        var reach = yautja.getBbWidth() * 2.0F + 1.0;
        return reach * reach;
    }

    private YautjaSensors() {
        throw new UnsupportedOperationException();
    }
}
