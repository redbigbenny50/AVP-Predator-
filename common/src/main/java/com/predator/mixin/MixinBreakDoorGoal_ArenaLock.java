package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaManager;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.goal.DoorInteractGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A door-breaking zombie leaves a fighting arena's doors alone. Vanilla's door break removes the block directly rather
 * than through destroyBlock, so the level-wide arena lock never sees it. Extends the goal's parent only to reach its
 * protected mob and door fields. Free when no fight is running.
 */
@Mixin(BreakDoorGoal.class)
public abstract class MixinBreakDoorGoal_ArenaLock extends DoorInteractGoal {

    private MixinBreakDoorGoal_ArenaLock(Mob mob) {
        super(mob);
    }

    @Inject(method = "canUse", at = @At("RETURN"), cancellable = true)
    private void avp_predator$arenaLockStart(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && ArenaManager.locked(this.mob.level(), this.doorPos)) {
            cir.setReturnValue(false);
        }
    }

    // A fight that starts while a zombie is already hitting the door stops it too.
    @Inject(method = "canContinueToUse", at = @At("RETURN"), cancellable = true)
    private void avp_predator$arenaLockContinue(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && ArenaManager.locked(this.mob.level(), this.doorPos)) {
            cir.setReturnValue(false);
        }
    }
}
