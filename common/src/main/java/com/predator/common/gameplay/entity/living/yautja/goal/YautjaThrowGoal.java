package com.predator.common.gameplay.entity.living.yautja.goal;

import com.blib.api.common.inventory.v1.BLibInventory;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.animation.YautjaAttackAnimation;
import com.predator.common.gameplay.entity.living.yautja.util.YautjaPredicates;
import com.predator.common.registry.init.item.PredatorItems;
import com.predator.util.ItemGoalUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;

/**
 * Throws the shuriken or smart disc at prey it cannot reach, such as up a tree with the trunk cut. Only when walking
 * has failed (repeated path failures, or the target is well above and it is not climbing); reachable prey gets the
 * blades. Claims no goal flags, so GOAP keeps movement.
 */
public class YautjaThrowGoal extends Goal {

    /** Ticks between throws. Long enough that being treed is a problem to solve, not an execution. */
    private static final int COOLDOWN_TICKS = 60;

    /** The tick the thrown weapon leaves the hand, or -1 when no throw is winding up. */
    private int releaseAtTick = -1;

    /** Which throw is winding up: the disc, or a shuriken. */
    private boolean releasingDisc;

    /** Blocks. Beyond this it will not bother. */
    private static final double MAX_RANGE = 24.0;

    /**
     * Blocks above the yautja before "up there" counts as a reason on its own. Keep equal to
     * {@code YautjaClimb.MIN_TARGET_HEIGHT}, or it could both climb and throw at one height, or neither.
     */
    private static final double MIN_TARGET_HEIGHT = 3.0;

    private final Yautja yautja;

    private int nextThrowTick;

    public YautjaThrowGoal(Yautja yautja) {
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

        // A throw winding up: keep facing, then release on the release frame if the target is alive and in sight and
        // the throwable is still in hand.
        if (releaseAtTick >= 0) {
            var mark = yautja.getTarget();

            if (mark != null && mark.isAlive()) {
                yautja.getLookControl().setLookAt(mark, 30.0F, 30.0F);
                yautja.setRangedHoldUntil(yautja.tickCount + 3);
            }

            if (yautja.tickCount >= releaseAtTick) {
                releaseAtTick = -1;

                var inHand = yautja.getMainHandItem();

                if (mark != null && mark.isAlive() && yautja.getSensing().hasLineOfSight(mark)) {
                    if (releasingDisc && inHand.is(PredatorItems.SMART_DISC.get())) {
                        ItemGoalUtil.shootSmartDisc(yautja);
                    } else if (!releasingDisc && inHand.is(PredatorItems.SHURIKEN.get())) {
                        ItemGoalUtil.shootShuriken(yautja);
                    }
                }
            }

            return;
        }

        if (yautja.tickCount < nextThrowTick) {
            return;
        }

        var target = yautja.getTarget();

        if (
            target == null
                || !target.isAlive()
                || !YautjaPredicates.isValidTarget(yautja, target)
                || yautja.distanceToSqr(target) > MAX_RANGE * MAX_RANGE
                || !yautja.getSensing().hasLineOfSight(target)
        ) {
            return;
        }

        if (!isUnreachable()) {
            return;
        }

        // Draw one from the rack if nothing throwable is in hand (matchWeaponTo often swaps throwables out).
        if (!isThrowable(yautja.getMainHandItem())) {
            if (!drawThrowable()) {
                return;
            }
        }

        var held = yautja.getMainHandItem();

        // Both throws leave on their release frame, not frame 0, after turning to face the target.
        if (held.is(PredatorItems.SMART_DISC.get())) {
            nextThrowTick = yautja.tickCount + COOLDOWN_TICKS;
            com.predator.common.gameplay.entity.living.yautja.ai.YautjaCombat.faceTarget(yautja, target);
            yautja.playAttackAnimation(YautjaAttackAnimation.THROW_SMARTDISC);
            releasingDisc = true;
            releaseAtTick = yautja.tickCount + YautjaAttackAnimation.THROW_SMARTDISC.impactTicks();

            return;
        }

        if (held.is(PredatorItems.SHURIKEN.get())) {
            nextThrowTick = yautja.tickCount + COOLDOWN_TICKS;
            com.predator.common.gameplay.entity.living.yautja.ai.YautjaCombat.faceTarget(yautja, target);
            yautja.playAttackAnimation(YautjaAttackAnimation.THROW_SHURIKEN);
            releasingDisc = false;
            releaseAtTick = yautja.tickCount + YautjaAttackAnimation.THROW_SHURIKEN.impactTicks();
        }
    }

    private static boolean isThrowable(ItemStack stack) {
        return stack.is(PredatorItems.SMART_DISC.get()) || stack.is(PredatorItems.SHURIKEN.get());
    }

    /**
     * Swaps a thrown weapon out of the rack and into the hand. Stows the held weapon first and checks it landed, as
     * {@code Yautja.matchWeaponTo} does; a failed stow on a full rack would destroy it.
     */
    private boolean drawThrowable() {
        // Not while the hand is locked: this bypasses matchWeaponTo, so it would replace a chosen weapon.
        if (yautja.isWeaponLocked()) {
            return false;
        }

        var inventory = yautja.getInventory();
        var wanted = inventory.hasItem(PredatorItems.SMART_DISC.get())
            ? PredatorItems.SMART_DISC.get()
            : inventory.hasItem(PredatorItems.SHURIKEN.get()) ? PredatorItems.SHURIKEN.get() : null;

        if (wanted == null) {
            return false;
        }

        if (!(inventory.removeItem(wanted) instanceof BLibInventory.RemoveResult.Success)) {
            return false;
        }

        var stowed = yautja.getMainHandItem().copy();

        if (!stowed.isEmpty() && !(inventory.addItemStack(stowed) instanceof BLibInventory.AddResult.Success)) {
            inventory.addItemStack(new ItemStack(wanted));

            return false;
        }

        yautja.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(wanted));

        return true;
    }

    /**
     * {@return whether walking to the target has stopped being an option}
     * <p>
     * Reads the navigator's own failure count rather than re-deriving reachability, so it can't disagree with the
     * navigator.
     */
    private boolean isUnreachable() {
        var target = yautja.getTarget();

        if (target == null) {
            return false;
        }

        if (yautja.getPathNavigator().getState().getConsecutiveFailures() > 0) {
            return true;
        }

        return target.getY() - yautja.getY() >= MIN_TARGET_HEIGHT && !yautja.isClimbing();
    }
}
