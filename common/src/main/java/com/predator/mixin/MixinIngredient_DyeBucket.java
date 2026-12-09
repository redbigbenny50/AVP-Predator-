package com.predator.mixin;

import com.predator.common.gameplay.dye.DyeBucketItem;
import com.predator.common.gameplay.dye.DyeItems;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets a dye bucket stand in for its colour's dye in any recipe; most recipes ask for an exact dye item, so a tag would
 * miss them. Both {@code test} (shaped) and {@code getStackingIds} (shapeless, via StackedContents) are covered; the
 * bucket returns with one use less via the loaders' remainder hooks ({@link DyeBucketItem}). Cheap: one instanceof for
 * other items, and vanilla caches the stacking ids per ingredient.
 */
@Mixin(Ingredient.class)
public abstract class MixinIngredient_DyeBucket {

    @Inject(method = "test(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"), cancellable = true)
    private void avp_predator$acceptDyeBucket(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || stack == null || !(stack.getItem() instanceof DyeBucketItem bucket)) {
            return;
        }

        // The probe is a plain dye item, so this cannot recurse into itself.
        if (((Ingredient) (Object) this).test(new ItemStack(DyeItem.byColor(bucket.color())))) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getStackingIds", at = @At("RETURN"))
    private void avp_predator$stackDyeBucket(CallbackInfoReturnable<IntList> cir) {
        IntList ids = cir.getReturnValue();

        // Vanilla and NeoForge cache an editable IntArrayList here, but a modded Ingredient might return a locked one
        // and editing that would throw inside the recipe book.
        if (!(ids instanceof it.unimi.dsi.fastutil.ints.IntArrayList)) {
            return;
        }

        for (var color : DyeColor.values()) {
            var dyeId = BuiltInRegistries.ITEM.getId(DyeItem.byColor(color));

            if (!ids.contains(dyeId)) {
                continue;
            }

            var bucketId = BuiltInRegistries.ITEM.getId(DyeItems.bucket(color).get());

            if (!ids.contains(bucketId)) {
                // Keep the list sorted, as vanilla leaves it.
                var at = 0;
                while (at < ids.size() && ids.getInt(at) < bucketId) {
                    at++;
                }
                ids.add(at, bucketId);
            }
        }
    }
}
