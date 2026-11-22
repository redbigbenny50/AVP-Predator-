package com.predator.mixin;

import com.predator.common.gameplay.item.mount.MountArmorItem;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 8 - veritanium horse and dog armour keep xenomorph acid off the animal (and, for a dog, off the armour itself,
 * which would otherwise soak it up and wear). The acid types are the {@code avp_predator:acid} damage type tag, whose
 * avp_alien entries are optional, so this is inert without avp_alien.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_MountArmorAcid {

    @Inject(method = "isInvulnerableTo", at = @At("RETURN"), cancellable = true)
    private void avp_predator$acidProofMountArmor(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && MountArmorItem.isAcidProof((LivingEntity) (Object) this, source)) {
            cir.setReturnValue(true);
        }
    }
}
