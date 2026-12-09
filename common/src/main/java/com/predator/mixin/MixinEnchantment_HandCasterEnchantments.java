package com.predator.mixin;

import com.predator.common.gameplay.item.HandCasterItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hand caster enchantments: bow enchantments come through the bow tag, but Infinity is refused here, and Quick Charge
 * alone is allowed (the crossbow tag would add Multishot and Piercing). Both are matched by effect, not name. Mending
 * can't apply: the caster has no durability. Hooks isPrimaryItem, canEnchant and isSupportedItem.
 */
@Mixin(Enchantment.class)
public abstract class MixinEnchantment_HandCasterEnchantments {

    @Shadow
    public abstract net.minecraft.core.component.DataComponentMap effects();

    @Inject(method = "isSupportedItem", at = @At("HEAD"), cancellable = true)
    private void avp_predator$handCasterSupported(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        decide(stack, cir);
    }

    @Inject(method = "isPrimaryItem", at = @At("HEAD"), cancellable = true)
    private void avp_predator$handCasterPrimary(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        decide(stack, cir);
    }

    @Inject(method = "canEnchant", at = @At("HEAD"), cancellable = true)
    private void avp_predator$handCasterAnvil(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        decide(stack, cir);
    }

    private void decide(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!(stack.getItem() instanceof HandCasterItem)) {
            return;
        }
        if (effects().has(EnchantmentEffectComponents.AMMO_USE)) {
            cir.setReturnValue(false); // Infinity
        } else if (effects().has(EnchantmentEffectComponents.CROSSBOW_CHARGE_TIME)) {
            cir.setReturnValue(true); // Quick Charge
        }
    }
}
