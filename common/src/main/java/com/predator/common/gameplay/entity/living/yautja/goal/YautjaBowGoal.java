package com.predator.common.gameplay.entity.living.yautja.goal;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.ai.YautjaSensors;
import com.predator.common.gameplay.entity.living.yautja.util.YautjaPredicates;
import com.predator.common.gameplay.entity.projectile.PlasmaBoltArrowProjectile;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Shooting whichever bow the yautja holds. Modelled on {@link YautjaDartGoal} (same range gates, never at contact
 * range), but it drives the bow clips around the shot: ready when a target is in range, shoot on each loose, putaway
 * once there is nothing to shoot at.
 */
public class YautjaBowGoal extends Goal {

    /** Ticks between arrows. Slower than the dart: a bow is drawn, not flicked. */
    private static final int COOLDOWN_TICKS = 45;

    /** Ticks the raise takes before the first arrow can leave; matches attack.bow.ready's 0.5 s. */
    private static final int READY_TICKS = 10;

    /** How long it holds the raised bow, aiming, before the first shot. Three quarters of a second. */
    private static final int AIM_TICKS = 15;

    /**
     * Ticks from the start of attack.bow.shoot to the loose: the clip snaps at 0.25 s. Read from the clip's keyframes;
     * change the clip and this must follow.
     */
    private static final int RELEASE_TICKS = 5;

    private static final double MAX_RANGE = 28.0;

    /** How long each refresh of the range hold lasts. Only needs to outlive one tick; short so the approach resumes. */
    private static final int RANGE_HOLD_TICKS = 3;

    private static final float VELOCITY = 2.6F;

    private static final float INACCURACY = 1.4F;

    private final Yautja yautja;

    private int nextShotTick;

    private int readyAtTick;

    private boolean raised;

    /** The tick the drawn arrow is loosed on, or -1 when nothing is being drawn. */
    private int releaseAtTick = -1;

    public YautjaBowGoal(Yautja yautja) {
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

        var held = yautja.getMainHandItem();
        // The veritanium bow needs arrows (never spent, but required, like all yautja ammo). The plasma bow needs
        // nothing.
        var isBow = held.is(PredatorItems.VERITANIUM_BOW.get())
            && (yautja.hasAmmo(net.minecraft.world.item.Items.ARROW) || yautja.hasAmmo(PredatorItems.VERITANIUM_ARROW.get()))
            || held.is(PredatorItems.PLASMA_BOW.get());
        var target = yautja.getTarget();
        var inRange = target != null
            && target.isAlive()
            && YautjaPredicates.isValidTarget(yautja, target)
            && yautja.distanceToSqr(target) <= MAX_RANGE * MAX_RANGE
            && yautja.distanceToSqr(target) > YautjaSensors.meleeReachSqr(yautja)
            && yautja.getSensing().hasLineOfSight(target);

        // A draw that reaches its release frame is loosed at a live target still in sight. Checked before the lowering
        // below, so a due draw still fires.
        if (releaseAtTick >= 0 && yautja.tickCount >= releaseAtTick) {
            releaseAtTick = -1;

            if (isBow && target != null && target.isAlive() && yautja.getSensing().hasLineOfSight(target)) {
                loose(held, target);
            }
        }

        if (!isBow || !inRange) {
            // Lower it once, not every tick.
            if (raised) {
                raised = false;

                // A lowered bow cancels the draw, or the pending release would loose from a bow on its way down.
                releaseAtTick = -1;
                yautja.getAnimationDispatcher().bowPutaway();
            }

            return;
        }

        // Hold range only during the draw (from draw start to the arrow leaving): without it the GOAP approach
        // (MOVE_TO_TARGET) runs into melee reach before the arrow leaves. Through the aim and the wait between arrows
        // it
        // weaves in instead (YautjaSkirmish), so it does not stand still at range.
        if (releaseAtTick >= 0) {
            yautja.setRangedHoldUntil(yautja.tickCount + RANGE_HOLD_TICKS);
        }

        // Face the target while aiming, moving or not.
        yautja.getLookControl().setLookAt(target, 30.0F, 30.0F);

        if (!raised) {
            raised = true;
            // Raise, then hold the aim briefly so the shot reads.
            readyAtTick = yautja.tickCount + READY_TICKS + AIM_TICKS;
            yautja.getAnimationDispatcher().bowReady();

            return;
        }

        // The raise and the aim must finish before the first arrow, and no shot may start while one is being drawn.
        if (yautja.tickCount < readyAtTick || yautja.tickCount < nextShotTick || releaseAtTick >= 0) {
            return;
        }

        nextShotTick = yautja.tickCount + COOLDOWN_TICKS;
        yautja.getAnimationDispatcher().bowShoot();

        // The arrow leaves on the clip's release frame (the snap at 0.25 s), not on frame 0.
        releaseAtTick = yautja.tickCount + RELEASE_TICKS;
    }

    /** Looses the arrow or bolt, aimed at where the target is now: it may have moved during the draw. */
    private void loose(ItemStack held, LivingEntity target) {
        var plasma = held.is(PredatorItems.PLASMA_BOW.get());
        var projectile = plasma ? new PlasmaBoltArrowProjectile(yautja.level(), yautja) : veritaniumArrow();
        var dx = target.getX() - yautja.getX();
        var dy = target.getY(0.5) - projectile.getY();
        var dz = target.getZ() - yautja.getZ();

        projectile.shoot(dx, dy, dz, VELOCITY, INACCURACY);
        yautja.level().addFreshEntity(projectile);

        // A yautja's plasma bow plays its fire sound, the same as a player's.
        yautja.level()
            .playSound(
                null,
                yautja.blockPosition(),
                plasma ? PredatorSoundEvents.PLASMA_BOW_FIRE.get() : SoundEvents.ARROW_SHOOT,
                SoundSource.HOSTILE,
                1.0F,
                1.0F
            );
    }

    /** A real arrow, so the veritanium bow's 1.3x and the tier's thrown multiplier both apply through the item. */
    private AbstractArrow veritaniumArrow() {
        // Veritanium arrows when it carries them (the 50/50 at spawn), vanilla ones otherwise.
        AbstractArrow arrow = yautja.hasAmmo(PredatorItems.VERITANIUM_ARROW.get())
            ? new com.predator.common.gameplay.entity.projectile.VeritaniumArrowEntity(
                yautja.level(),
                yautja,
                new ItemStack(PredatorItems.VERITANIUM_ARROW.get()),
                yautja.getMainHandItem()
            )
            : new Arrow(yautja.level(), yautja, new ItemStack(Items.ARROW), yautja.getMainHandItem());

        arrow.setBaseDamage(
            com.predator.common.gameplay.entity.living.yautja.YautjaTier.scaleThrown(
                yautja,
                (float) (arrow.getBaseDamage() * com.predator.common.gameplay.item.bow.VeritaniumBowItem.DAMAGE_MULTIPLIER)
            )
        );

        return arrow;
    }
}
