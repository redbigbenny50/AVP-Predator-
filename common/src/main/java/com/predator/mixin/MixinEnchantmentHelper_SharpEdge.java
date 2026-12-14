package com.predator.mixin;

import com.predator.common.gameplay.workstation.sharpen.Sharpening;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Metalsmith's edge adds its damage where vanilla adds enchantment damage. Both melee paths call this
 * ({@code ServerPlayer.getEnchantedDamage} and {@code Mob.doHurtTarget}), and so do thrown tridents, combi sticks,
 * spears and the whip lash; each of those wears the edge on a hit (see Sharpening).
 */
@Mixin(EnchantmentHelper.class)
public abstract class MixinEnchantmentHelper_SharpEdge {

    @Inject(method = "modifyDamage", at = @At("RETURN"), cancellable = true)
    private static void avp_predator$sharpEdge(
        ServerLevel level,
        ItemStack weapon,
        Entity target,
        DamageSource source,
        float damage,
        CallbackInfoReturnable<Float> cir
    ) {
        var bonus = Sharpening.bonus(weapon);

        if (bonus > 0.0F) {
            cir.setReturnValue(cir.getReturnValue() + bonus);
        }
    }
}
