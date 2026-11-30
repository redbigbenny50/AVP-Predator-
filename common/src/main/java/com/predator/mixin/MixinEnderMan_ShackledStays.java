package com.predator.mixin;

import com.predator.common.gameplay.shackle.Shackles;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 29 - [stated] shackles bind "an enemy that cant break out". An enderman teleports when it is hurt (from hurt, not
 * its AI, so the shackle hold never stopped it) and would simply blink out of them. Bound, it stays put. The private
 * teleport(x, y, z) is where every enderman teleport lands, so the hurt, projectile and rain cases are all covered.
 */
@Mixin(EnderMan.class)
public abstract class MixinEnderMan_ShackledStays {

    @Inject(method = "teleport(DDD)Z", at = @At("HEAD"), cancellable = true)
    private void avp_predator$shackledEndermenStay(double x, double y, double z, CallbackInfoReturnable<Boolean> callback) {
        if (Shackles.isShackled((EnderMan) (Object) this)) {
            callback.setReturnValue(false);
        }
    }
}
