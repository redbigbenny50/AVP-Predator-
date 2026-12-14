package com.predator.common.gameplay.entity.living.yautja.goal;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.animation.YautjaAttackAnimation;
import com.predator.common.gameplay.entity.living.yautja.util.YautjaPredicates;
import com.predator.common.gameplay.entity.projectile.CombiStickProjectile;
import com.predator.common.gameplay.item.combistick.CombiStickItem;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;

/**
 * Throwing the combi stick at prey it cannot close on. Costs the yautja nothing: the projectile is a fresh stack and
 * the hand is untouched (as the Drowned does with its trident), so it stays armed. Only the owner can pick the spear
 * up, so players cannot farm it. A separate attack from the melee combo, so a swipe never launches the weapon.
 */
public class YautjaSpearThrowGoal extends Goal {

    /** Long: a thrown spear is occasional, not a rate of fire. */
    private static final int COOLDOWN_TICKS = 160;

    /** Beyond melee reach; inside it the swipe/stab combo is used instead. */
    private static final double MIN_RANGE = 5.0;

    /** The tick the spear is let go on, or -1 when no throw is winding up. */
    private int releaseAtTick = -1;

    private static final double MAX_RANGE = 22.0;

    private static final float THROW_SPEED = 2.2F;

    private final Yautja yautja;

    private int nextThrowTick;

    public YautjaSpearThrowGoal(Yautja yautja) {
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
        if (yautja.level().isClientSide) {
            return;
        }

        // Mid wind-up: keep facing the target and keep range, then let go on the release frame.
        if (releaseAtTick >= 0) {
            var mark = yautja.getTarget();

            if (mark != null && mark.isAlive()) {
                yautja.getLookControl().setLookAt(mark, 30.0F, 30.0F);

                // Hold range through the wind-up, as the bow does, or the approach runs into melee and the first swing
                // cuts the
                // clip off.
                yautja.setRangedHoldUntil(yautja.tickCount + 3);
            }

            if (yautja.tickCount >= releaseAtTick) {
                releaseAtTick = -1;

                if (mark != null && mark.isAlive() && yautja.getSensing().hasLineOfSight(mark)) {
                    release(mark);
                }
            }

            return;
        }

        if (yautja.tickCount < nextThrowTick) {
            return;
        }

        // Only with an extended stick; a collapsed one has no blades.
        var held = yautja.getMainHandItem();

        if (!(held.getItem() instanceof CombiStickItem) || !CombiStickItem.stateOf(held).canAttack()) {
            return;
        }

        var target = yautja.getTarget();

        if (
            target == null
                || !target.isAlive()
                || !YautjaPredicates.isValidTarget(yautja, target)
                || !yautja.getSensing().hasLineOfSight(target)
        ) {
            return;
        }

        var distanceSqr = yautja.distanceToSqr(target);

        if (distanceSqr < MIN_RANGE * MIN_RANGE || distanceSqr > MAX_RANGE * MAX_RANGE) {
            return;
        }

        nextThrowTick = yautja.tickCount + COOLDOWN_TICKS;

        // Turn to the target before the wind-up, so the throw does not go into whatever it was facing.
        com.predator.common.gameplay.entity.living.yautja.ai.YautjaCombat.faceTarget(yautja, target);
        yautja.playAttackAnimation(YautjaAttackAnimation.SPEAR_THROW);

        // The spear leaves on the clip's release frame (YautjaAttackAnimation.SPEAR_THROW.impactTicks()), not frame 0.
        releaseAtTick = yautja.tickCount + YautjaAttackAnimation.SPEAR_THROW.impactTicks();
    }

    /** Lets go of the spear, aimed at where the target is NOW. */
    private void release(net.minecraft.world.entity.LivingEntity mark) {
        // Fresh stack: using the held one would disarm the yautja.
        var spear = new CombiStickProjectile(
            yautja.level(),
            yautja,
            new ItemStack(PredatorItems.COMBI_STICK.get())
        );

        // Aimed at the target, not along the body's facing, which may have turned mid wind-up.
        var dx = mark.getX() - spear.getX();
        var dy = mark.getY(0.5) - spear.getY();
        var dz = mark.getZ() - spear.getZ();

        spear.shoot(dx, dy, dz, THROW_SPEED, 1.0F);
        yautja.level().addFreshEntity(spear);
    }
}
