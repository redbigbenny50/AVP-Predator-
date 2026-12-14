package com.predator.mixin.cloak;

import com.predator.common.gameplay.cloak.PredatorCloakManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Feeds landed damage into the cloak's absorption budget. At RETURN and gated on the result, so blocked, cancelled and
 * invulnerability-window hits do not count.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_CloakDamage {

    @Inject(method = "hurt", at = @At("RETURN"))
    private void predator$absorbCloakDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue())) {
            return;
        }

        var self = LivingEntity.class.cast(this);

        if (self.level().isClientSide) {
            return;
        }

        PredatorCloakManager.onDamaged(self, source, amount);
    }

    /**
     * A player's death switches their cloaking devices off before the inventory drops or is kept, so neither the
     * respawned player nor whoever picks the device up comes back cloaked without the toggle and its cooldown.
     */
    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    private void predator$cloakOffOnDeath(ServerLevel level, DamageSource source, CallbackInfo callback) {
        if (LivingEntity.class.cast(this) instanceof ServerPlayer player) {
            PredatorCloakManager.onDeath(player);
        }
    }
}
