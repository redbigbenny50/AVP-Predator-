package com.predator.mixin;

import com.predator.common.gameplay.freeze.FreezeBridge;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A mob frozen by the stand-in freeze (avp_human not installed) breaks out on a real attack or heavy fall, as with
 * avp_human's freeze: {@link FreezeBridge#onHurtStandIn}. Only once the damage has landed.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_StandInIceBreak {

    @Inject(method = "hurt", at = @At("RETURN"))
    private void avp_predator$standInIceBreak(DamageSource source, float amount, CallbackInfoReturnable<Boolean> callback) {
        if (Boolean.TRUE.equals(callback.getReturnValue())) {
            FreezeBridge.onHurtStandIn((LivingEntity) (Object) this, source, amount);
        }
    }
}
