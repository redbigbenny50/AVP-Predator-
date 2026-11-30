package com.predator.mixin;

import com.predator.common.gameplay.challenge.YoungbloodChallenge;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 23 - the Youngblood Challenge waits for the challenger to drink the Healing and Regeneration potions dropped
 * between duels. ⚠ HEAD, so the stack still holds its potion (finishUsingItem empties it into a glass bottle).
 */
@Mixin(PotionItem.class)
public abstract class MixinPotionItem_ChallengeDrink {

    @Inject(method = "finishUsingItem", at = @At("HEAD"))
    private void avp_predator$challengeDrink(
        ItemStack stack,
        Level level,
        LivingEntity entity,
        CallbackInfoReturnable<ItemStack> callback
    ) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            var contents = stack.get(DataComponents.POTION_CONTENTS);

            if (contents != null) {
                YoungbloodChallenge.onDrink(player, contents);
            }
        }
    }
}
