package com.predator.mixin;

import com.predator.common.gameplay.entity.projectile.VeritaniumArrowEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Veritanium arrows bypass armour. Done on the victim because vanilla builds the arrow's damage source inside
 * AbstractArrow.onHitEntity: armour and toughness are skipped when the direct entity is a veritanium arrow; Protection
 * enchantments still apply. Yautja override this with their tier armour and repeat the check.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_VeritaniumArrowArmor {

    @Inject(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), cancellable = true)
    private void avp_predator$veritaniumArrowPierces(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if (source.getDirectEntity() instanceof VeritaniumArrowEntity) {
            cir.setReturnValue(amount);
        }
    }
}
