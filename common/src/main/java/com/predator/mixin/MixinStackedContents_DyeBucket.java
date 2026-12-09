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
 * Lets a used dye bucket count in shapeless recipes. Vanilla's accountSimpleStack skips damaged stacks, and a dye
 * bucket stores its uses as damage, so otherwise only a brand-new bucket would work.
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
