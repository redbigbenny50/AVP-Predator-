package com.predator.mixin;

import com.predator.common.gameplay.workstation.sharpen.Sharpening;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Nov 8 - the Metalsmith's edge on any item: a player's hit wears it down (where vanilla wears the weapon), and every
 * honed item shows "Sharpened +2 (87 hits)" under its name. A mixin because the edge goes on other mods' weapons too.
 */
@Mixin(ItemStack.class)
public abstract class MixinItemStack_SharpEdge {

    @Inject(method = "hurtEnemy", at = @At("HEAD"))
    private void avp_predator$wearEdge(LivingEntity target, Player attacker, CallbackInfoReturnable<Boolean> cir) {
        if (!attacker.level().isClientSide) {
            Sharpening.onHit((ItemStack) (Object) this);
        }
    }

    @Inject(method = "getTooltipLines", at = @At("RETURN"))
    private void avp_predator$edgeTooltip(
        Item.TooltipContext context,
        Player player,
        TooltipFlag flag,
        CallbackInfoReturnable<List<Component>> cir
    ) {
        var line = Sharpening.tooltip((ItemStack) (Object) this);

        if (line == null) {
            return;
        }

        var lines = cir.getReturnValue();

        try {
            lines.add(Math.min(1, lines.size()), line);
        } catch (UnsupportedOperationException ignored) {
            // A hidden tooltip returns an immutable empty list: nothing is shown, so nothing to add.
        }
    }
}
