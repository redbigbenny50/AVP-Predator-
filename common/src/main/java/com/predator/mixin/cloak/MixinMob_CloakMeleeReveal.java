package com.predator.mixin.cloak;

import com.predator.common.gameplay.cloak.PredatorCloakManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The mob half of the melee reveal: a cloaked yautja drops its field for two seconds after landing a blow. Mobs attack
 * through {@code Mob#doHurtTarget}, not {@code Player#attack}, so they need their own hook. Only when the blow landed
 * ({@code doHurtTarget} returned true).
 */
@Mixin(Mob.class)
public abstract class MixinMob_CloakMeleeReveal {

    @Inject(method = "doHurtTarget", at = @At("RETURN"))
    private void predator$revealOnMobMelee(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue())) {
            return;
        }

        var self = Mob.class.cast(this);

        if (self.level().isClientSide) {
            return;
        }

        PredatorCloakManager.onMeleeHit(self);
    }
}
