package com.predator.mixin;

import com.predator.common.gameplay.dye.DyeBucketItem;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nov 7 - shapeless recipes count the crafting grid through StackedContents, and vanilla's accountSimpleStack leaves
 * out every DAMAGED stack (so a worn tool is never eaten by a recipe). A used dye bucket is "damaged" - that is how its
 * uses are stored - so without this only a brand-new bucket would work in shapeless dye recipes. Verified in the 1.21.1
 * bytecode: accountSimpleStack checks isDamaged, isEnchanted and CUSTOM_NAME, then accountStack.
 */
@Mixin(StackedContents.class)
public abstract class MixinStackedContents_DyeBucket {

    @Shadow
    public abstract void accountStack(ItemStack stack);

    @Inject(method = "accountSimpleStack", at = @At("HEAD"), cancellable = true)
    private void avp_predator$countUsedDyeBucket(ItemStack stack, CallbackInfo ci) {
        if (stack.getItem() instanceof DyeBucketItem && stack.isDamaged()) {
            accountStack(stack);
            ci.cancel();
        }
    }
}
