package com.predator.common.gameplay.entity.living.yautja.goal;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.ai.YautjaSensors;
import com.predator.common.gameplay.entity.living.yautja.util.YautjaPredicates;
import com.predator.common.gameplay.entity.projectile.VeritaniumDartProjectile;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Fires darts from the wrist bracer in a straight line while in water, with no attack animation: the one weapon that
 * works while swimming. No goal flags, so it never interrupts the GOAP swim.
 */
public class YautjaDartGoal extends Goal {

    /** Ticks between darts: enough to pressure a swimmer, slow enough to dodge by moving. */
    private static final int COOLDOWN_TICKS = 30;

    /** Blocks. Beyond this it does not bother; the dart flies flat but the yautja still has to see you. */
    private static final double MAX_RANGE = 24.0;

    /** Launch speed: high and flat, helped by the dart's low gravity. */
    private static final float VELOCITY = 2.2F;

    /** Spread. Small: a dart is aimed, not sprayed. */
    private static final float INACCURACY = 1.0F;

    private final Yautja yautja;

    private int nextShotTick;

    public YautjaDartGoal(Yautja yautja) {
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
        if (yautja.level().isClientSide || !yautja.isInWater()) {
            return;
        }

        // Guards live in tick, not canUse: canUse runs only once, since canContinueToUse is always true.

        // Both hands on the battleaxe: it must put it away to use gauntlet weapons.
        if (yautja.getMainHandItem().getItem() instanceof com.predator.common.gameplay.item.battleaxe.BattleaxeItem) {
            return;
        }

        // Needs darts in its inventory, but never spends them (see Yautja.hasAmmo).
        if (!yautja.hasAmmo(com.predator.common.registry.init.item.PredatorItems.VERITANIUM_DART.get())) {
            return;
        }

        if (yautja.tickCount < nextShotTick) {
            return;
        }

        var target = yautja.getTarget();

        if (
            target == null
                || !target.isAlive()
                || !YautjaPredicates.isValidTarget(yautja, target)
                || yautja.distanceToSqr(target) > MAX_RANGE * MAX_RANGE
                // No darts inside melee reach: the same boundary the melee action uses, so it never does both.
                || yautja.distanceToSqr(target) <= YautjaSensors.meleeReachSqr(yautja)
                || !yautja.getSensing().hasLineOfSight(target)
        ) {
            return;
        }

        nextShotTick = yautja.tickCount + COOLDOWN_TICKS;

        var dart = new VeritaniumDartProjectile(yautja.level(), yautja);

        // Aimed at centre mass and not led: a dart this fast arrives almost at once.
        var dx = target.getX() - yautja.getX();
        var dy = target.getY(0.5) - dart.getY();
        var dz = target.getZ() - yautja.getZ();

        dart.shoot(dx, dy, dz, VELOCITY, INACCURACY);
        yautja.level().addFreshEntity(dart);

        yautja.level()
            .playSound(
                null,
                yautja.blockPosition(),
                // The player's gauntlet dart sound, at GauntletLauncher's volume and pitch.
                com.predator.common.registry.init.PredatorSoundEvents.GAUNTLET_DART.get(),
                SoundSource.HOSTILE,
                0.7F,
                1.6F
            );
    }
}
