package com.predator.mixin;

import com.predator.common.gameplay.workstation.sharpen.Sharpening;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A thrown trident gets the Metalsmith's edge bonus (it goes through {@code EnchantmentHelper.modifyDamage}), so its
 * hits wear the edge as melee hits do. Hooked where vanilla runs the trident's post-attack effects, which only happens
 * on the server after a hit that landed. The weapon item is the stack that is picked back up.
 */
@Mixin(ThrownTrident.class)
public abstract class MixinThrownTrident_SharpEdge {

    @Inject(
        method = "onHitEntity",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;doPostAttackEffectsWithItemSource(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/item/ItemStack;)V"
        )
    )
    private void avp_predator$wearEdge(EntityHitResult result, CallbackInfo ci) {
        Sharpening.onHit(((ThrownTrident) (Object) this).getWeaponItem());
    }
}
