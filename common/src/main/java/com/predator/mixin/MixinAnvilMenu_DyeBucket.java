package com.predator.mixin;

import com.predator.common.gameplay.dye.DyeBucketItem;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dye buckets keep their uses as item damage, so the anvil merged two of them like tools and added a 12% bonus: free
 * dye for a little XP. Two dye buckets in the anvil give nothing; renaming a single bucket still works.
 */
@Mixin(AnvilMenu.class)
public abstract class MixinAnvilMenu_DyeBucket {

    @Shadow
    @Final
    private DataSlot cost;

    @Inject(method = "createResult", at = @At("RETURN"))
    private void avp_predator$noDyeBucketMerge(CallbackInfo ci) {
        var menu = (AnvilMenu) (Object) this;

        if (
            menu.getSlot(AnvilMenu.INPUT_SLOT).getItem().getItem() instanceof DyeBucketItem
                && menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem().getItem() instanceof DyeBucketItem
        ) {
            menu.getSlot(AnvilMenu.RESULT_SLOT).set(ItemStack.EMPTY);
            cost.set(0);
        }
    }
}
