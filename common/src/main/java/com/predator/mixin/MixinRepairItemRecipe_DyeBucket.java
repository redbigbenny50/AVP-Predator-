package com.predator.mixin;

import com.predator.common.gameplay.dye.DyeBucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dye buckets keep their uses as item damage and hand themselves back as a crafting leftover, so vanilla's repair
 * recipe (two damaged items of a kind in the grid) merged them AND gave both back: unlimited dye buckets. They are
 * never combined that way.
 */
@Mixin(RepairItemRecipe.class)
public abstract class MixinRepairItemRecipe_DyeBucket {

    @Inject(method = "canCombine", at = @At("HEAD"), cancellable = true)
    private static void avp_predator$noDyeBucketRepair(ItemStack first, ItemStack second, CallbackInfoReturnable<Boolean> cir) {
        if (first.getItem() instanceof DyeBucketItem || second.getItem() instanceof DyeBucketItem) {
            cir.setReturnValue(false);
        }
    }
}
