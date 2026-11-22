package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaFights;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 8 - an arena enderman stays where the fight is (MobArena's monster-teleporting off). Every enderman teleport -
 * random, towards a target, or away from a projectile - goes through this one method.
 */
@Mixin(EnderMan.class)
public abstract class MixinEnderMan_ArenaTeleport {

    @Inject(method = "teleport(DDD)Z", at = @At("HEAD"), cancellable = true)
    private void avp_predator$arenaStay(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (ArenaFights.isArenaMob((EnderMan) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
