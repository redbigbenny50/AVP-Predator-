package com.predator.common.gameplay.entity.living.yautja.goal;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaThreatAssessment;
import com.predator.common.gameplay.entity.living.yautja.animation.YautjaAttackAnimation;
import com.predator.common.gameplay.item.battleaxe.BattleaxeItem;
import com.predator.common.gameplay.item.battleaxe.BattleaxeSlam;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * The yautja's battleaxe ground slam: a situational crowd answer, not part of the combo. Cooldown is 90 s against one
 * or two foes, 30 s when {@link #OUTNUMBERED_COUNT} or more are within the slam's reach when it fires (foes further out
 * do not count).
 */
public class YautjaBattleaxeSlamGoal extends Goal {

    /** 90 seconds against one or two. */
    public static int COOLDOWN_FEW_TICKS = 20 * 90;

    /** 30 seconds when outnumbered. */
    public static int COOLDOWN_OUTNUMBERED_TICKS = 20 * 30;

    /** Foes in reach that count as "outnumbered". */
    public static int OUTNUMBERED_COUNT = 3;

    /**
     * Ticks from the start of the slam clip to the axe meeting the ground, read from the clip
     * (YautjaAttackAnimation.BATTLEAXE_SLAM).
     */
    private static int impactTicks() {
        return YautjaAttackAnimation.BATTLEAXE_SLAM.impactTicks();
    }

    /**
     * Ticks the slam clip plays for at its speed (1.42 s / 0.65). Melee is held off this long, or the next battleaxe
     * swing would restart the attack track and cut the slam off.
     */
    private static final int SLAM_ACTIVE_TICKS = 44;

    private final Yautja yautja;

    private int nextSlamTick;

    private int impactTick = -1;

    /** Tick the slam's downswing sound plays on, or -1. See BattleaxeSounds - its peak lands with the impact. */
    private int swingSoundTick = -1;

    public YautjaBattleaxeSlamGoal(Yautja yautja) {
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
        if (!(yautja.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        // The swing sound plays at the top of the swing, as the axe starts to fall.
        if (swingSoundTick >= 0 && yautja.tickCount >= swingSoundTick) {
            swingSoundTick = -1;
            com.predator.common.gameplay.item.battleaxe.BattleaxeSounds.playSlamSwing(yautja);
        }

        // Land a slam already in progress, even if the target died mid-swing - the axe is already coming down.
        if (impactTick >= 0) {
            if (yautja.tickCount >= impactTick) {
                impactTick = -1;
                BattleaxeSlam.perform(serverLevel, yautja, (float) yautja.getAttributeValue(Attributes.ATTACK_DAMAGE));
            }

            return;
        }

        if (!(yautja.getMainHandItem().getItem() instanceof BattleaxeItem) || yautja.tickCount < nextSlamTick) {
            return;
        }

        // The crowd count is a box search, so only a yautja that is fighting runs it: with a target, or hit in the
        // last 5 seconds (the same gate as the rush).
        if (yautja.getTarget() == null && yautja.getLastHurtByMob() == null) {
            return;
        }

        var inReach = countInReach();

        if (inReach == 0) {
            return;
        }

        yautja.playAttackAnimation(YautjaAttackAnimation.BATTLEAXE_SLAM);
        impactTick = yautja.tickCount + impactTicks();
        swingSoundTick = yautja.tickCount + com.predator.common.gameplay.item.battleaxe.BattleaxeSounds.yautjaSlamSwingTick(impactTicks());

        // The yell starts as the axe goes up, so it peaks as it comes down.
        com.predator.common.gameplay.entity.living.yautja.YautjaSounds.heavyAttack(yautja);

        // Melee waits until the slam has played out: combat paces from lastMeleeAttackTick, so pushing it forward
        // starts the
        // next swing after the slam.
        yautja.setLastMeleeAttackTick(yautja.tickCount + SLAM_ACTIVE_TICKS - 18);
        nextSlamTick = yautja.tickCount + (inReach >= OUTNUMBERED_COUNT ? COOLDOWN_OUTNUMBERED_TICKS : COOLDOWN_FEW_TICKS);
    }

    private int countInReach() {
        var radiusSqr = BattleaxeSlam.RADIUS * BattleaxeSlam.RADIUS;

        return (int) YautjaThreatAssessment.crowd(yautja)
            .stream()
            .filter(foe -> foe.distanceToSqr(yautja) <= radiusSqr)
            .count();
    }
}
