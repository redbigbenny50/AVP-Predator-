package com.predator.common.gameplay.entity.living.yautja.goal;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.ai.YautjaCombat;
import com.predator.common.gameplay.entity.living.yautja.animation.YautjaAttackAnimation;
import com.predator.common.gameplay.entity.living.yautja.util.YautjaPredicates;
import com.predator.common.gameplay.entity.projectile.FirePelletProjectile;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.HitResult;

/**
 * Fire pellets: when the target is hidden behind flammable cover (leaves, wood, wool, anything lava could ignite), fire
 * a pellet at that block to burn it away. Never when mobGriefing is off. Same gauntlet rules as the dart, net and whip:
 * not with the battleaxe in hand, and needs pellets in the rack (never spent).
 */
public class YautjaFirePelletGoal extends Goal {

    public static int COOLDOWN_TICKS = 20 * 5;

    private static final double MAX_RANGE = 24.0D;

    private static final float PELLET_SPEED = 1.5F;

    private final Yautja yautja;

    private int nextShotTick;

    public YautjaFirePelletGoal(Yautja yautja) {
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
        if (!(yautja.level() instanceof ServerLevel level) || yautja.tickCount < nextShotTick) {
            return;
        }

        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }

        if (yautja.getMainHandItem().getItem() instanceof com.predator.common.gameplay.item.battleaxe.BattleaxeItem) {
            return;
        }

        if (!yautja.hasAmmo(PredatorItems.FIRE_PELLET.get())) {
            return;
        }

        var target = yautja.getTarget();

        if (target == null || !target.isAlive() || !YautjaPredicates.isValidTarget(yautja, target)) {
            return;
        }

        // Range first: it is cheap, the sight check is a raycast.
        if (yautja.distanceToSqr(target) > MAX_RANGE * MAX_RANGE || yautja.getSensing().hasLineOfSight(target)) {
            return;
        }

        // What stands between them? Only flammable cover is worth a pellet.
        var eye = yautja.getEyePosition();
        var hit = level.clip(
            new ClipContext(eye, target.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, yautja)
        );

        if (hit.getType() != HitResult.Type.BLOCK || !level.getBlockState(hit.getBlockPos()).ignitedByLava()) {
            return;
        }

        nextShotTick = yautja.tickCount + COOLDOWN_TICKS;
        YautjaCombat.faceTarget(yautja, target);
        yautja.playAttackAnimation(YautjaAttackAnimation.WRIST_FIRE);

        var pellet = new FirePelletProjectile(level, yautja);
        var aim = hit.getLocation().subtract(eye);

        pellet.setPos(eye.x, eye.y - 0.3D, eye.z);
        pellet.shoot(aim.x, aim.y, aim.z, PELLET_SPEED, 0.0F);
        level.addFreshEntity(pellet);

        // The player's gauntlet pellet sound (GauntletLauncher: volume 0.6, pitch 1.4).
        if (!yautja.isSilent()) {
            level.playSound(
                null,
                yautja.getX(),
                yautja.getY(),
                yautja.getZ(),
                com.predator.common.registry.init.PredatorSoundEvents.GAUNTLET_PELLET.get(),
                net.minecraft.sounds.SoundSource.HOSTILE,
                0.6F,
                1.4F
            );
        }
    }
}
