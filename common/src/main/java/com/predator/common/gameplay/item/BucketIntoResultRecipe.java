package com.predator.common.gameplay.item;

import com.mojang.serialization.MapCodec;
import com.predator.common.registry.init.PredatorRecipeSerializers;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.jetbrains.annotations.NotNull;

/**
 * A shapeless recipe whose filled bucket goes into the result, so its empty bucket is not left in the grid as a free
 * bucket (e.g. water bucket + dirt = mud bucket). Still a {@link ShapelessRecipe}, so the recipe book and viewers show
 * it as before. Only bucket remainders are dropped; other remainders stay.
 */
public class BucketIntoResultRecipe extends ShapelessRecipe {

    public BucketIntoResultRecipe(ShapelessRecipe base) {
        // getResultItem ignores the registries it is given, so an empty lookup is enough to copy the result out.
        super(base.getGroup(), base.category(), base.getResultItem(RegistryAccess.EMPTY), base.getIngredients());
    }

    @Override
    public @NotNull NonNullList<ItemStack> getRemainingItems(@NotNull CraftingInput input) {
        var remaining = super.getRemainingItems(input);

        for (var slot = 0; slot < remaining.size(); slot++) {
            if (remaining.get(slot).is(net.minecraft.world.item.Items.BUCKET)) {
                remaining.set(slot, ItemStack.EMPTY);
            }
        }

        return remaining;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return PredatorRecipeSerializers.BUCKET_INTO_RESULT.get();
    }

    /** Reads and writes exactly like a vanilla shapeless recipe - only the type id differs. */
    public static class Serializer implements RecipeSerializer<BucketIntoResultRecipe> {

        private static final MapCodec<BucketIntoResultRecipe> CODEC = RecipeSerializer.SHAPELESS_RECIPE.codec()
            .xmap(BucketIntoResultRecipe::new, recipe -> recipe);

        private static final StreamCodec<RegistryFriendlyByteBuf, BucketIntoResultRecipe> STREAM_CODEC =
            RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(BucketIntoResultRecipe::new, recipe -> recipe);

        @Override
        public @NotNull MapCodec<BucketIntoResultRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, BucketIntoResultRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
