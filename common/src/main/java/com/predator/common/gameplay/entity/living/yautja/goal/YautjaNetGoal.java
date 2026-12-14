package com.predator.common.gameplay.entity.living.yautja.goal;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaThreatAssessment;
import com.predator.common.gameplay.entity.living.yautja.animation.YautjaAttackAnimation;
import com.predator.common.gameplay.entity.living.yautja.util.YautjaPredicates;
import com.predator.common.gameplay.entity.projectile.NetProjectile;
import com.predator.common.gameplay.net.PredatorNet;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Firing the gauntlet net. The net immobilises and does no damage, so it is a control tactic, not a weapon. Flagless,
 * like the caster, dart and throw goals: GOAP owns movement.
 */
public class YautjaNetGoal extends Goal {

    /** Ticks between shots. Long: spamming a net reads as a stun-lock. */
    private static final int COOLDOWN_TICKS = 200;

    private static final double MIN_RANGE = 6.0;

    private static final double MAX_RANGE = 20.0;

    private final Yautja yautja;

    private int nextShotTick;

    public YautjaNetGoal(Yautja yautja) {
        this.yautja = yautja;
    }

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return true;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (yautja.level().isClientSide || yautja.tickCount < nextShotTick) {
            return;
        }

        // These guards live here, not in canUse: canUse is only asked when the goal starts.
        // The battleaxe takes both hands, so the gauntlet cannot fire.
        if (yautja.getMainHandItem().getItem() instanceof com.predator.common.gameplay.item.battleaxe.BattleaxeItem) {
            return;
        }

        // No ammunition, no shot. Never spent, only required. See Yautja.hasAmmo.
        if (!yautja.hasAmmo(com.predator.common.registry.init.item.PredatorItems.NET.get())) {
            return;
        }

        // Thrown only when outnumbered (YautjaThreatAssessment, the same rule the evasion leap uses), when it needs to
        // recover and has something to heal with, or by a clan that closes in (the Midnight), to pin prey while it
        // closes
        // the distance. MIN_RANGE keeps it from netting anything close up.
        // No target, no net: checked first so a calm yautja never runs the crowd search below.
        if (yautja.getTarget() == null) {
            return;
        }

        if (
            !yautja.closesIn()
                && !YautjaThreatAssessment.isOutnumbered(yautja)
                && !(yautja.needsRecovery() && yautja.hasHealingItem())
        ) {
            return;
        }

        var target = yautja.getTarget();

        if (
            target == null
                || !target.isAlive()
                || !YautjaPredicates.isValidTarget(yautja, target)
                || !PredatorNet.canBeNetted(target)
                || !yautja.getSensing().hasLineOfSight(target)
        ) {
            return;
        }

        var distanceSqr = yautja.distanceToSqr(target);

        if (distanceSqr < MIN_RANGE * MIN_RANGE || distanceSqr > MAX_RANGE * MAX_RANGE) {
            return;
        }

        nextShotTick = yautja.tickCount + COOLDOWN_TICKS;
        com.predator.common.gameplay.entity.living.yautja.ai.YautjaCombat.faceTarget(yautja, target);

        // The gauntlet fires the net on land, so it plays the wrist clips; the aim is stamped before the projectile so
        // the
        // arm is up as the net leaves.
        yautja.playAttackAnimation(YautjaAttackAnimation.WRIST_FIRE);

        var net = new NetProjectile(yautja.level(), yautja);

        // At the target, not along the body's facing (look control turns the head, so a strafing yautja's net left
        // sideways). A little lift for the net's drop, as a snow golem aims its snowballs.
        var aim = target.getBoundingBox().getCenter().subtract(yautja.getEyePosition());
        var lift = Math.sqrt(aim.x * aim.x + aim.z * aim.z) * 0.2D;

        net.shoot(aim.x, aim.y + lift, aim.z, 1.4F, 1.0F);
        yautja.level().addFreshEntity(net);

        // The same launch sound as the player's gauntlet net (GauntletLauncher: volume 0.8, pitch 1.0), hostile
        // channel.
        if (!yautja.isSilent()) {
            yautja.level()
                .playSound(
                    null,
                    yautja.getX(),
                    yautja.getY(),
                    yautja.getZ(),
                    PredatorSoundEvents.GAUNTLET_NET.get(),
                    // Imported, not written in full: the local "net" (the projectile) shadows the net.minecraft package
                    // here.
                    SoundSource.HOSTILE,
                    0.8F,
                    1.0F
                );
        }
    }
}
