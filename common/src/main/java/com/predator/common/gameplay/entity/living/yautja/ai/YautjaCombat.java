package com.predator.common.gameplay.entity.living.yautja.ai;

import com.blib.api.common.goap.v1.GOAPSensors;
import com.blib.api.common.goap.v1.action.ActionMasks;
import com.blib.api.common.goap.v1.action.BLibAction;
import com.blib.api.common.goap.v1.action.impl.NeoMoveToPosAction;
import com.blib.api.common.goap.v1.action.impl.NeoWanderAction;
import com.just.ai.goap.action.Action;
import com.just.ai.goap.condition.expression.Expressions;
import com.just.ai.goap.goal.Goal;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaMovement;
import com.predator.common.gameplay.entity.living.yautja.animation.YautjaAttackAnimation;
import com.predator.common.gameplay.item.battleaxe.BattleaxeItem;
import com.predator.common.gameplay.item.combistick.CombiStickItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The yautja's combat and idle goals and actions. An action ends only when the world state satisfies its effects, so
 * every effect must name a key some sensor flips. Masks decide which plans may run at once, so they are a contract.
 */
public final class YautjaCombat {

    /** Ticks between ordinary swings. */
    private static final int ATTACK_COOLDOWN_TICKS = 20;

    /**
     * Ticks between battleaxe swings. Each clip moves until 0.75 s (about 18 ticks at its 0.85 playback) and the next
     * swing restarts the track, so shorter cuts swings off. Still faster than a player's.
     */
    private static final int BATTLEAXE_COOLDOWN_TICKS = 18;

    private static int attackCooldown(Yautja yautja) {
        if (yautja.getMainHandItem().getItem() instanceof BattleaxeItem) {
            return BATTLEAXE_COOLDOWN_TICKS;
        }

        // The half-speed stab runs 27 ticks; the ordinary 20 would cut it off.
        if (yautja.getMainHandItem().getItem() instanceof CombiStickItem) {
            return COMBI_STICK_COOLDOWN_TICKS;
        }

        return ATTACK_COOLDOWN_TICKS;
    }

    /** Longer than the half-speed stab (27 ticks), so a combo never cuts one off. */
    private static final int COMBI_STICK_COOLDOWN_TICKS = 28;

    /** How far away a held blow may still connect, squared. Reach plus the step the prey may have taken. */
    private static final double STRIKE_REACH_SQR = 4.5D * 4.5D;

    /** The front arc a held blow must still be inside to land: 55 degrees either side of straight ahead. */
    private static final double FRONT_ARC_COS = Math.cos(Math.toRadians(55.0D));

    /** Shortest pause between wanders. A hunter that never stands still reads as a wind-up toy. */
    private static final int MIN_REST_TICKS = 60;

    /** Randomised extra pause on top, so a group of them does not move in lockstep. */
    private static final int EXTRA_REST_TICKS = 140;

    /** Blocks. How far ahead of fleeing prey the chase will aim. */
    private static final double MAX_INTERCEPT_LEAD = 8.0;

    /**
     * Blocks above the yautja before prey counts as elevated. Must match {@code YautjaClimb.MIN_TARGET_HEIGHT} and
     * {@code YautjaThrowGoal.MIN_TARGET_HEIGHT}, or it walks to trunks it won't climb or throws at reachable prey.
     */
    private static final double ELEVATED_PREY_HEIGHT = 3.0;

    /** How far down to look for the footing under elevated prey. Taller than any tree worth climbing. */
    private static final int MAX_GROUND_SCAN = 32;

    /** Blocks. How far from under the prey to look for something worth climbing. */
    private static final int CLIMB_APPROACH_RADIUS = 4;

    /** Matches YautjaClimb.MIN_WALL_HEIGHT: the climb refuses anything shorter, so do not walk to one. */
    private static final int CLIMBABLE_COLUMN_HEIGHT = 2;

    // -----------------------------------------------------------------------------------------------------------
    // Combat
    // -----------------------------------------------------------------------------------------------------------

    public static final Goal KILL_TARGET = Goal.builder("YautjaKillTarget")
        .addPrecondition(GOAPSensors.HAS_ATTACK_TARGET.key(), Expressions.Boolean.isTrue())
        .addDesiredCondition(GOAPSensors.HAS_ATTACK_TARGET.key().asDerived(), Expressions.Boolean.isFalse())
        .build();

    /** Whether the skirmish leg was reached last tick, so the next leg starts on the other side. Action-scoped. */
    private static final com.just.ai.goap.StateKey<Boolean> LEG_REACHED = com.just.ai.goap.StateKey.sensed(
        "yautja_skirmish_leg_reached"
    );

    /**
     * Closes the distance through {@link NeoMoveToPosAction} (BLib's pathfinder; {@code Yautja} is a
     * {@code PathNavigatorUser}). Aims at an intercept point, not the prey's feet, since the chase outruns a sprinter.
     */
    public static final Action<Yautja> MOVE_TO_TARGET = BLibAction.<Yautja>builder("YautjaMoveToTarget")
        .addMasks(ActionMasks.MOVE, ActionMasks.LOOK)
        .markInterruptible()
        .addPrecondition(GOAPSensors.HAS_ATTACK_TARGET.key(), Expressions.Boolean.isTrue())
        .addPrecondition(YautjaSensors.IS_TARGET_IN_MELEE_RANGE_KEY, Expressions.Boolean.isFalse())
        // Hold position after a fall-back leap, or the chase walks straight back into the crowd inside the caster's
        // disengage range. YautjaFallBackGoal ends the hold once the distance is bought.
        .addPrecondition(YautjaSensors.IS_HOLDING_RANGE_KEY, Expressions.Boolean.isFalse())
        .addEffect(YautjaSensors.IS_TARGET_IN_MELEE_RANGE_KEY.asDerived(), true)
        .withPerformCallback(context -> {
            var yautja = context.getActor();
            var target = context.getWorldState().getOrNull(GOAPSensors.NEAREST_ATTACKABLE_TARGET.key());

            if (target == null || target.isNone()) {
                return Action.Signal.ABORT;
            }

            var prey = target.unwrap();

            yautja.getLookControl().setLookAt(prey);

            // Prey up a tree: walk to the trunk, not at the sky. See groundBeneathElevatedPrey.
            var approach = groundBeneathElevatedPrey(yautja, prey);

            // With a ranged weapon and the prey in sight, weave side to side with the odd hop. See YautjaSkirmish.
            if (approach == null && YautjaSkirmish.shouldSkirmish(yautja, prey)) {
                var legReached = context.getBlackboard(com.just.ai.goap.state.Blackboard.Scope.ACTION)
                    .getOrDefault(LEG_REACHED, false);
                var leg = YautjaSkirmish.legTarget(yautja, prey, legReached);
                var weave = NeoMoveToPosAction.perform(
                    context,
                    leg,
                    YautjaSkirmish.SKIRMISH_SPEED_MODIFIER,
                    yautja.level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)
                );

                context.getBlackboard(com.just.ai.goap.state.Blackboard.Scope.ACTION)
                    .set(LEG_REACHED, weave == NeoMoveToPosAction.Result.FINISHED);

                if (weave != NeoMoveToPosAction.Result.NO_PATH) {
                    YautjaSkirmish.maybeHop(yautja, prey);
                    return Action.Signal.CONTINUE;
                }

                // An unreachable leg swaps sides and falls through to the straight chase this tick, so a blocked weave
                // never stalls.
                YautjaSkirmish.legBlocked(yautja);
            }

            var result = NeoMoveToPosAction.perform(
                context,
                approach != null ? approach : interceptPoint(yautja, prey),
                YautjaMovement.CHASE_SPEED_MODIFIER,
                // The fourth argument is allowBlockBreaking and overrides the navigator's own setting (the three-arg
                // overload passes false). Only with mobGriefing on: BLib does not check the gamerule itself.
                yautja.level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)
            );

            return result == NeoMoveToPosAction.Result.NO_PATH
                ? Action.Signal.ABORT
                : Action.Signal.CONTINUE;
        })
        .withFinishCallback(NeoMoveToPosAction::onFinish)
        .build();

    /**
     * Swings. Claims USE_MAIN_HAND and LOOK but not MOVE, so it can run alongside the plasma caster, which claims
     * nothing.
     */
    public static final Action<Yautja> MELEE_ATTACK = BLibAction.<Yautja>builder("YautjaMeleeAttack")
        .addMasks(ActionMasks.USE_MAIN_HAND, ActionMasks.LOOK)
        .addPrecondition(YautjaSensors.IS_TARGET_IN_MELEE_RANGE_KEY, Expressions.Boolean.isTrue())
        .addEffect(GOAPSensors.HAS_ATTACK_TARGET.key().asDerived(), false)
        .withPerformCallback(context -> {
            var yautja = context.getActor();
            var target = context.getWorldState().getOrNull(GOAPSensors.NEAREST_ATTACKABLE_TARGET.key());

            if (target == null || target.isNone()) {
                return Action.Signal.ABORT;
            }

            var prey = target.unwrap();

            yautja.getLookControl().setLookAt(prey);

            if (yautja.tickCount - yautja.getLastMeleeAttackTick() >= attackCooldown(yautja)) {
                yautja.setLastMeleeAttackTick(yautja.tickCount);
                strike(yautja, prey);
            }

            return Action.Signal.CONTINUE;
        })
        .build();

    // -----------------------------------------------------------------------------------------------------------
    // Idle
    // -----------------------------------------------------------------------------------------------------------

    public static final Goal SATISFY_BOREDOM = Goal.builder("YautjaSatisfyBoredom")
        .addPrecondition(YautjaSensors.IS_BORED_KEY, Expressions.Boolean.isTrue())
        .addDesiredCondition(YautjaSensors.IS_BORED_KEY.asDerived(), Expressions.Boolean.isFalse())
        .build();

    /**
     * Roams at walking pace. Speed 1.0 (the raw attribute) is what makes this the walk and the chase the run.
     */
    public static final Action<Yautja> WANDER = BLibAction.<Yautja>builder("YautjaWander")
        .addMask(ActionMasks.MOVE)
        .markInterruptible()
        .addEffect(YautjaSensors.IS_BORED_KEY.asDerived(), false)
        .withPerformCallback(context -> NeoWanderAction.perform(context, 12, 6, 1.0, arrived -> {
            NeoWanderAction.onFinish(arrived);

            // Arriving is what makes the boredom goal satisfiable - see YautjaSensors.IS_BORED.
            var yautja = arrived.getActor();
            yautja.restFor(MIN_REST_TICKS + yautja.getRandom().nextInt(EXTRA_REST_TICKS));
        }))
        .withFinishCallback(NeoWanderAction::onFinish)
        .build();

    /** {@return the attack this swing should use} */
    private static YautjaAttackAnimation selectStep(Yautja yautja, boolean armed) {
        // Swimming uses the swim attack at full damage: the standing combo makes no sense mid-water. Gated on
        // isSwimming (the same test that picks the swim clip), not isInWater, so wading keeps the full combo. The combo
        // is not consumed.
        if (yautja.isSwimming()) {
            return YautjaAttackAnimation.SWIM;
        }

        // A Hunter fighting an unarmed player fights bare-handed: the punch is the combo's only bladeless step. The
        // combo is not consumed.
        if (yautja.isHuntBareHanded()) {
            return YautjaAttackAnimation.BARE;
        }

        // The combi stick has its own combo and clips, so check it before the generic armed branch.
        if (yautja.getMainHandItem().getItem() instanceof CombiStickItem) {
            return yautja.nextSpearStep();
        }

        // The battleaxe has its own clips and extends AxeItem, so check it before the generic armed branch.
        if (yautja.getMainHandItem().getItem() instanceof BattleaxeItem) {
            return yautja.nextBattleaxeStep();
        }

        return armed ? YautjaAttackAnimation.WEAPON : yautja.nextMeleeStep();
    }

    private static void strike(Yautja yautja, LivingEntity prey) {
        // Armed, so the whole combo is replaced by the weapon swing - see YautjaAttackAnimation.WEAPON.
        var armed = yautja.getMainHandItem().getItem() instanceof net.minecraft.world.item.SwordItem
            || yautja.getMainHandItem().getItem() instanceof net.minecraft.world.item.AxeItem;
        var step = selectStep(yautja, armed);
        var base = (float) yautja.getAttributeValue(Attributes.ATTACK_DAMAGE) * step.damageMultiplier();
        var source = yautja.damageSources().mobAttack(yautja);
        var damage = base * armourPiercingScale(prey, source, base, step.armourPiercing());

        // Face the prey first, or the swing plays wherever it faces while the damage lands behind it.
        faceTarget(yautja, prey);
        yautja.playAttackAnimation(step);
        yautja.swing(InteractionHand.MAIN_HAND);

        // The battleaxe strike sound for this step, timed to the impact frame. A no-op for non-battleaxe steps.
        com.predator.common.gameplay.item.battleaxe.BattleaxeSounds.scheduleYautjaStrike(yautja, step);

        // And the plasma sword swing sound when the armed clip is swung with the sword.
        if (
            step == YautjaAttackAnimation.WEAPON
                && yautja.getMainHandItem().getItem() instanceof com.predator.common.gameplay.item.PlasmaSwordItem
        ) {
            com.predator.common.gameplay.item.PlasmaSwordItem.scheduleYautjaSwing(yautja, step.impactTicks());
        }

        // A combo's finishing blow (the step with knockback) gets the yell; every other swing a grunt.
        if (step.knockback() > 0.0F) {
            com.predator.common.gameplay.entity.living.yautja.YautjaSounds.heavyAttack(yautja);
        } else {
            com.predator.common.gameplay.entity.living.yautja.YautjaSounds.attack(yautja);
        }

        if (step.impactTicks() <= 0) {
            land(yautja, prey, damage, step);

            return;
        }

        // Held until the clip's impact frame. See YautjaAttackAnimation.
        yautja.setPendingStrike(prey, damage, step, yautja.tickCount + step.impactTicks());
    }

    /**
     * Lands a strike held for its impact frame, only if the prey is still alive, within reach and in front.
     */
    public static void tickPendingStrike(Yautja yautja) {
        // Before the early return below: the swing sound plays whether or not the blow still has a target.
        com.predator.common.gameplay.item.battleaxe.BattleaxeSounds.tickYautja(yautja);

        var prey = yautja.getPendingStrikePrey();

        if (prey == null || yautja.tickCount < yautja.getPendingStrikeTick()) {
            return;
        }

        var damage = yautja.getPendingStrikeDamage();
        var step = yautja.getPendingStrikeStep();

        yautja.clearPendingStrike();

        if (!prey.isAlive() || yautja.distanceToSqr(prey) > STRIKE_REACH_SQR || !isInFront(yautja, prey)) {
            return;
        }

        land(yautja, prey, damage, step);
    }

    private static void land(Yautja yautja, LivingEntity prey, float damage, YautjaAttackAnimation step) {
        if (!prey.hurt(yautja.damageSources().mobAttack(yautja), damage)) {
            // A blow that did not land (blocked, invulnerable) makes no hit sound, as in vanilla.
            return;
        }

        // The honor code's reveal: a landed melee blow drops the cloak, as the lunge (doHurtTarget) already did. These
        // blows skip doHurtTarget, so a yautja could fight on fully cloaked.
        com.predator.common.gameplay.cloak.PredatorCloakManager.onMeleeHit(yautja);

        // A yautja's hurt() call plays no weapon sound, so play what a player's hit would: the knockback sound for the
        // finisher, the strong hit otherwise. The battleaxe always crits (sparks and sound, see
        // BattleaxeItem.hurtEnemy), and the plasma sword sets the target on fire here because a yautja's strike skips
        // the item's hurtEnemy.
        if (yautja.getMainHandItem().getItem() instanceof com.predator.common.gameplay.item.PlasmaSwordItem) {
            prey.igniteForSeconds(com.predator.common.gameplay.item.PlasmaSwordItem.IGNITE_SECONDS);
        }

        var battleaxe = yautja.getMainHandItem().getItem() instanceof BattleaxeItem;

        if (battleaxe && yautja.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            serverLevel.getChunkSource()
                .broadcast(
                    yautja,
                    new net.minecraft.network.protocol.game.ClientboundAnimatePacket(
                        prey,
                        net.minecraft.network.protocol.game.ClientboundAnimatePacket.CRITICAL_HIT
                    )
                );
        }

        yautja.level()
            .playSound(
                null,
                prey.getX(),
                prey.getY(),
                prey.getZ(),
                battleaxe
                    ? SoundEvents.PLAYER_ATTACK_CRIT
                    : step.knockback() > 0.0F ? SoundEvents.PLAYER_ATTACK_KNOCKBACK : SoundEvents.PLAYER_ATTACK_STRONG,
                yautja.getSoundSource(),
                1.0F,
                1.0F
            );

        // After the hurt, or vanilla's hit knockback overwrites it. The finisher's shove resets the spear's fighting
        // distance.
        if (step.knockback() > 0.0F) {
            var away = prey.position().subtract(yautja.position());
            prey.knockback(step.knockback(), -away.x, -away.z);
        }
    }

    /**
     * Turns body, head and facing onto the prey at once, so the clip plays toward it. Public because the spear throw
     * uses it too.
     */
    public static void faceTarget(Yautja yautja, LivingEntity prey) {
        var dx = prey.getX() - yautja.getX();
        var dz = prey.getZ() - yautja.getZ();
        var yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);

        yautja.setYRot(yaw);
        yautja.yBodyRot = yaw;
        yautja.yHeadRot = yaw;
        yautja.getLookControl().setLookAt(prey);
    }

    /** {@return whether the prey is within the yautja's front arc} */
    private static boolean isInFront(Yautja yautja, LivingEntity prey) {
        var toPrey = prey.position().subtract(yautja.position()).multiply(1, 0, 1);

        if (toPrey.lengthSqr() < 1.0E-4D) {
            return true;
        }

        var facing = net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, yautja.getYRot());

        return facing.dot(toPrey.normalize()) >= FRONT_ARC_COS;
    }

    /**
     * Damage multiplier that makes armour absorb as if {@code piercing} of it were gone. Vanilla has no partial armour
     * bypass, so the damage is boosted by the ratio of the two absorb results instead. Unarmoured prey gets 1.
     */
    private static float armourPiercingScale(LivingEntity prey, DamageSource source, float base, float piercing) {
        if (piercing <= 0.0F) {
            return 1.0F;
        }

        var armour = (float) prey.getAttributeValue(Attributes.ARMOR);
        var toughness = (float) prey.getAttributeValue(Attributes.ARMOR_TOUGHNESS);

        var normal = CombatRules.getDamageAfterAbsorb(prey, base, source, armour, toughness);
        var pierced = CombatRules.getDamageAfterAbsorb(prey, base, source, armour * (1.0F - piercing), toughness);

        return normal <= 0.0F ? 1.0F : pierced / normal;
    }

    /**
     * {@return the ground beneath prey that is above and out of reach, or null when it is reachable normally} BLib
     * cannot path to mid-air, so for prey up a tree this walks to the trunk's foot where the climb can take over. Only
     * when the prey is genuinely above, or a jumping player would be aimed behind.
     */
    private static @Nullable Vec3 groundBeneathElevatedPrey(Yautja yautja, LivingEntity prey) {
        if (prey.getY() - yautja.getY() < ELEVATED_PREY_HEIGHT) {
            return null;
        }

        var level = yautja.level();
        var scan = BlockPos.containing(prey.getX(), prey.getY(), prey.getZ());

        // Skip leaves on the way down: leaves are full collision cubes, so prey on a canopy would otherwise "stand" on
        // a point up in the branches.
        for (var drop = 0; drop < MAX_GROUND_SCAN; drop++) {
            var below = scan.below();
            var state = level.getBlockState(below);

            if (!state.is(BlockTags.LEAVES) && state.isCollisionShapeFullBlock(level, below)) {
                // Under a platform the first solid block is the platform itself, which the yautja cannot path onto. If
                // the ground found is still well above the yautja, find where the structure can be climbed from
                // instead.
                if (scan.getY() - yautja.getY() > ELEVATED_PREY_HEIGHT) {
                    var start = ClimbStart.find(yautja, prey);

                    // No climb leads up there (or one already failed) and it has a grenade: back off to where it can
                    // see the prey and let the grenade goal throw. See ThrowStand.
                    if (
                        (start == null
                            || com.predator.common.gameplay.entity.living.yautja.YautjaSiege.hasRecentClimbFailure(yautja, prey))
                            && ThrowStand.hasGrenade(yautja)
                    ) {
                        var stand = ThrowStand.find(yautja, prey);

                        if (stand != null) {
                            return stand;
                        }
                    }

                    return start != null ? start : approachBesideClimbable(yautja, scan);
                }

                return approachBesideClimbable(yautja, scan);
            }

            scan = below;
        }

        return null;
    }

    /**
     * {@return a standing spot beside something climbable near {@code ground}, or {@code ground} itself} The climb only
     * grabs a hold it is already beside, and a canopy is wider than its trunk. The plain ground point is still
     * reachable and is where the throw goal wants the yautja anyway.
     */
    private static Vec3 approachBesideClimbable(Yautja yautja, BlockPos ground) {
        var level = yautja.level();

        for (var radius = 0; radius <= CLIMB_APPROACH_RADIUS; radius++) {
            for (var dx = -radius; dx <= radius; dx++) {
                for (var dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }

                    var candidate = ground.offset(dx, 0, dz);

                    if (!level.getBlockState(candidate).isAir()) {
                        continue;
                    }

                    for (var side : Direction.Plane.HORIZONTAL) {
                        if (isClimbableColumn(yautja, candidate.relative(side))) {
                            return Vec3.atBottomCenterOf(candidate);
                        }
                    }
                }
            }
        }

        return Vec3.atBottomCenterOf(ground);
    }

    /**
     * {@return whether this column is something {@code YautjaClimb} would grab} The same tests the climb uses: a sturdy
     * full block at least {@link #CLIMBABLE_COLUMN_HEIGHT} high.
     */
    private static boolean isClimbableColumn(Yautja yautja, BlockPos base) {
        var level = yautja.level();

        for (var height = 0; height < CLIMBABLE_COLUMN_HEIGHT; height++) {
            var pos = base.above(height);

            if (!level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)) {
                return false;
            }
        }

        return true;
    }

    /**
     * {@return where to path so the yautja arrives where the prey is going} Leads by the prey's velocity times the time
     * to cover the gap, capped at {@link #MAX_INTERCEPT_LEAD}.
     */
    private static Vec3 interceptPoint(Yautja yautja, LivingEntity prey) {
        // Known movement: a player's server-side delta movement stays near zero while they run.
        var velocity = prey.getKnownMovement();
        var horizontal = new Vec3(velocity.x, 0.0, velocity.z);

        if (horizontal.length() < 1.0E-4) {
            return prey.position();
        }

        // Blocks per tick, not the raw attribute, or every lead falls short.
        var blocksPerTick = YautjaMovement.chaseBlocksPerTick(
            yautja.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)
        );

        if (blocksPerTick <= 0.0) {
            return prey.position();
        }

        var ticksToClose = yautja.distanceTo(prey) / blocksPerTick;
        var lead = horizontal.scale(ticksToClose);

        // Capped: long-range sprinting prey gives a lead of tens of blocks, past anywhere useful.
        if (lead.length() > MAX_INTERCEPT_LEAD) {
            lead = lead.normalize().scale(MAX_INTERCEPT_LEAD);
        }

        return prey.position().add(lead);
    }

    private YautjaCombat() {
        throw new UnsupportedOperationException();
    }
}
