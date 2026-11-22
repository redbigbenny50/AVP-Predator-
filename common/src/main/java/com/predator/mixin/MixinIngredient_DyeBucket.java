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
 * Nov 7 - [stated] a dye bucket "can be used as dye in recipes at the cost of one durability".
 * <p>
 * Most recipes ask for an exact dye item, not a tag, so tagging the buckets would miss them. Instead, wherever an
 * ingredient accepts a colour's dye, the dye bucket of that colour is accepted too. Recipes are matched two ways and
 * both need it:
 * <ul>
 * <li>{@code test}: shaped recipes, and anything else that checks stack by stack.</li>
 * <li>{@code getStackingIds}: shapeless recipes, which count items by id through StackedContents and never call test.
 * The bucket's id is added to any ingredient whose ids include a dye.</li>
 * </ul>
 * The bucket comes back with one use less through the loaders' crafting-remainder hooks (see {@link DyeBucketItem}).
 * <p>
 * Cost: test only does extra work when it already returned false AND the stack is a dye bucket - one instanceof for
 * every other item. getStackingIds is cached per ingredient by vanilla; this runs once per ingredient and edits the
 * cached list in place, after which it is a contains() check.
 */
@Mixin(Ingredient.class)
public abstract class MixinIngredient_DyeBucket {

    @Inject(method = "test(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"), cancellable = true)
    private void avp_predator$acceptDyeBucket(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || stack == null || !(stack.getItem() instanceof DyeBucketItem bucket)) {
            return;
        }

        // ⚠ The probe is a plain dye item, so this cannot recurse into itself.
        if (((Ingredient) (Object) this).test(new ItemStack(DyeItem.byColor(bucket.color())))) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getStackingIds", at = @At("RETURN"))
    private void avp_predator$stackDyeBucket(CallbackInfoReturnable<IntList> cir) {
        IntList ids = cir.getReturnValue();

        // Vanilla and NeoForge both cache a plain, editable IntArrayList here; a mod subclassing Ingredient might hand
        // back a locked one. Editing that would throw inside the recipe book - so only ever edit a list that allows it.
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
