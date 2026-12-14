package com.predator.common.gameplay.entity.living.worshipper;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.item.BowItem;

import java.util.EnumSet;

/** The worshippers' fighting and sleeping goals. */
public final class WorshipperGoals {

    private WorshipperGoals() {}

    /** Close in and strike: warriors with the spear combo, the others with an iron sword. */
    public static final class Melee extends MeleeAttackGoal {

        private final WorshipperEntity worshipper;

        public Melee(WorshipperEntity worshipper) {
            super(worshipper, 0.75D, true);
            this.worshipper = worshipper;
        }

        @Override
        public boolean canUse() {
            return worshipper.getJob() != WorshipperJob.CHOSEN && !worshipper.usesBow() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return worshipper.getJob() != WorshipperJob.CHOSEN && !worshipper.usesBow() && super.canContinueToUse();
        }
    }

    /**
     * Warriors throw spears from 5 to 16 blocks out with line of sight (every 4-6 seconds); closer than that the melee
     * goal takes over.
     */
    public static final class SpearThrow extends Goal {

        private static final double MIN_SQR = 25.0D;

        private static final double MAX_SQR = 256.0D;

        private final WorshipperEntity worshipper;

        /**
         * Tick count of the next allowed throw. Measured against tickCount because an idle goal's canUse only runs
         * every other tick, so a counter decremented there would double every gap.
         */
        private int nextThrowTick;

        private int windup;

        public SpearThrow(WorshipperEntity worshipper) {
            this.worshipper = worshipper;
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (worshipper.tickCount < nextThrowTick || !worshipper.isWarrior()) {
                return false;
            }
            var target = worshipper.getTarget();
            if (target == null || !target.isAlive()) {
                return false;
            }
            var d = worshipper.distanceToSqr(target);
            return d >= MIN_SQR && d <= MAX_SQR && worshipper.getSensing().hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return windup > 0 && worshipper.getTarget() != null && worshipper.getTarget().isAlive();
        }

        @Override
        public void start() {
            windup = 8;
            worshipper.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            var target = worshipper.getTarget();
            if (target == null) {
                windup = 0;
                return;
            }
            worshipper.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (--windup == 0) {
                worshipper.throwSpear(target);
                nextThrowTick = worshipper.tickCount + 80 + worshipper.getRandom().nextInt(41);
            }
        }
    }

    /** Archers keep 6-12 blocks back, draw for a second and loose. */
    public static final class Bow extends Goal {

        private final WorshipperEntity worshipper;

        private int draw;

        private int cooldown;

        private int seeTime;

        public Bow(WorshipperEntity worshipper) {
            this.worshipper = worshipper;
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return worshipper.usesBow() && worshipper.getJob() != WorshipperJob.CHOSEN && worshipper.getTarget() != null
                && worshipper.getTarget().isAlive() && worshipper.getMainHandItem().getItem() instanceof BowItem;
        }

        @Override
        public void stop() {
            worshipper.setAiming(false);
            draw = 0;
            seeTime = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            var target = worshipper.getTarget();
            if (target == null) {
                return;
            }

            var distance = worshipper.distanceToSqr(target);
            var sees = worshipper.getSensing().hasLineOfSight(target);
            seeTime = sees ? seeTime + 1 : 0;

            if (distance > 144.0D || !sees) {
                worshipper.getNavigation().moveTo(target, 0.7D);
            } else if (distance < 36.0D) {
                var away = worshipper.position().subtract(target.position()).normalize().scale(4.0D).add(worshipper.position());
                worshipper.getNavigation().moveTo(away.x, away.y, away.z, 0.7D);
            } else {
                worshipper.getNavigation().stop();
            }

            worshipper.getLookControl().setLookAt(target, 30.0F, 30.0F);

            if (--cooldown > 0) {
                worshipper.setAiming(false);
                return;
            }

            if (sees && seeTime > 5) {
                worshipper.setAiming(true);
                if (++draw >= 20) {
                    worshipper.performRangedAttack(target, 1.0F);
                    draw = 0;
                    cooldown = 20 + worshipper.getRandom().nextInt(15);
                    worshipper.setAiming(false);
                }
            } else {
                draw = 0;
                worshipper.setAiming(false);
            }
        }
    }

    /** To bed at night, like a villager; any bed the tribe uses - vanilla beds and the worshipper furniture beds. */
    public static final class Sleep extends Goal {

        private final WorshipperEntity worshipper;

        private int repath;

        /** Tries in a row that did not bring the worshipper at least a block closer to its bed (unreachable bed). */
        private int stalled;

        private double lastRepathDistanceSqr;

        public Sleep(WorshipperEntity worshipper) {
            this.worshipper = worshipper;
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return worshipper.isSleepTime() && worshipper.getBedPos() != null && worshipper.getTarget() == null
                && worshipper.getRemainingPersistentAngerTime() <= 0;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            repath = 0;
            stalled = 0;
            lastRepathDistanceSqr = Double.MAX_VALUE;
        }

        @Override
        public void stop() {
            worshipper.getUp();
            worshipper.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            var bed = worshipper.getBedPos();
            if (bed == null) {
                return;
            }
            if (worshipper.isResting()) {
                worshipper.getNavigation().stop();
                return;
            }
            var d = worshipper.distanceToSqr(bed.getX() + 0.5D, bed.getY() + 0.5D, bed.getZ() + 0.5D);
            if (d <= 2.25D) {
                worshipper.getNavigation().stop();
                worshipper.lieDown(bed);
                return;
            }
            // Re-path on the timer only, so an unreachable bed does not cost a path search every tick; each try without
            // progress stretches the wait (2 s up to 10 s).
            if (--repath <= 0) {
                stalled = d < lastRepathDistanceSqr - 1.0D ? 0 : Math.min(stalled + 1, 4);
                lastRepathDistanceSqr = d;
                repath = 40 * (1 + stalled);
                worshipper.getNavigation().moveTo(bed.getX() + 0.5D, bed.getY(), bed.getZ() + 0.5D, 0.6D);
            }
        }
    }
}
