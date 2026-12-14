package com.predator.mixin;

import com.predator.common.gameplay.dye.DyeBucketItem;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dye buckets keep their uses as item damage, so the grindstone merged two of them like tools, adding 5% of the uses on
 * top for free and refilling half-used buckets to full. Two dye buckets in the grindstone give nothing; a single bucket
 * still goes through as vanilla handles it.
 */
@Mixin(GrindstoneMenu.class)
public abstract class MixinGrindstoneMenu_DyeBucket {

    @Inject(method = "computeResult", at = @At("HEAD"), cancellable = true)
    private void avp_predator$noDyeBucketMerge(ItemStack inputItem, ItemStack additionalItem, CallbackInfoReturnable<ItemStack> cir) {
        if (inputItem.getItem() instanceof DyeBucketItem && additionalItem.getItem() instanceof DyeBucketItem) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
