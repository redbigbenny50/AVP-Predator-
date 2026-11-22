package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaFights;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 8 - an arena mob never goes through a portal: it would leave the round without dying, and the round would count
 * it as killed.
 */
@Mixin(Entity.class)
public abstract class MixinEntity_ArenaPortal {

    @Inject(method = "canUsePortal", at = @At("HEAD"), cancellable = true)
    private void avp_predator$arenaNoPortal(boolean allowPassengers, CallbackInfoReturnable<Boolean> cir) {
        if (ArenaFights.isArenaMob((Entity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
