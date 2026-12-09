package com.predator.mixin;

import com.predator.common.gameplay.item.mount.MountArmorItem;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Armorer's dog armour on wolves (and avp_human's marine dog, which is a Wolf). Vanilla hard-codes
 * {@code Items.WOLF_ARMOR} in {@code hasArmor} and {@code mobInteract}; everything else (damage soak, crack overlay,
 * shearing, the armour layer) goes through {@code hasArmor}, so these two hooks are all dog armour needs.
 */
@Mixin(Wolf.class)
public abstract class MixinWolf_MountArmor {

    @Inject(method = "hasArmor", at = @At("RETURN"), cancellable = true)
    private void avp_predator$hasDogArmor(CallbackInfoReturnable<Boolean> cir) {
        if (
            !cir.getReturnValueZ() && ((Wolf) (Object) this).getBodyArmorItem().getItem() instanceof MountArmorItem armor && !armor.kind()
                .isHorse()
        ) {
            cir.setReturnValue(true);
        }
    }

    /** The owner puts dog armour on a grown, unarmoured wolf: vanilla's own rule for wolf armour. */
    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void avp_predator$equipDogArmor(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        var wolf = (Wolf) (Object) this;
        var stack = player.getItemInHand(hand);

        if (!(stack.getItem() instanceof MountArmorItem armor) || armor.kind().isHorse()) {
            return;
        }

        if (!wolf.isOwnedBy(player) || !wolf.getBodyArmorItem().isEmpty() || wolf.isBaby()) {
            return;
        }

        if (!wolf.level().isClientSide) {
            wolf.setBodyArmorItem(stack.copyWithCount(1));
            stack.consume(1, player);
            wolf.playSound(SoundEvents.ARMOR_EQUIP_WOLF.value(), 1.0F, 1.0F);
        }

        cir.setReturnValue(InteractionResult.sidedSuccess(wolf.level().isClientSide));
    }
}
