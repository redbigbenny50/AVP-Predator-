package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaFights;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nov 8 - an arena enderman never picks up a block of the arena (it removes the block without breaking it). */
@Mixin(targets = "net.minecraft.world.entity.monster.EnderMan$EndermanTakeBlockGoal")
public abstract class MixinEndermanTakeBlockGoal_Arena {

    @Shadow
    @Final
    private EnderMan enderman;

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void avp_predator$arenaTakesNothing(CallbackInfoReturnable<Boolean> cir) {
        if (ArenaFights.isArenaMob(enderman)) {
            cir.setReturnValue(false);
        }
    }
}
