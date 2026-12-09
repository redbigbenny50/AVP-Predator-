package com.predator.mixin;

import com.predator.common.gameplay.shackle.Shackles;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A shackled enderman cannot teleport out of its shackles. Its teleports come from hurt, not its AI, so the shackle
 * hold did not stop them; every one goes through the private teleport(x, y, z).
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
