package com.predator.common.gameplay.item;

import com.mojang.serialization.MapCodec;
import com.predator.common.gameplay.gauntlet.destruct.GauntletSelfDestruct;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.PredatorRecipeSerializers;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * A shapeless recipe that only takes an empty, unarmed gauntlet (breaking one down into its plasma core). Crafting a
 * gauntlet that still held a cloaking device, casters, nets or darts deleted all of it. Still a
 * {@link ShapelessRecipe}, so the recipe book and viewers show it as before.
 */
public class EmptyGauntletRecipe extends ShapelessRecipe {

    public EmptyGauntletRecipe(ShapelessRecipe base) {
        // getResultItem ignores the registries it is given, so an empty lookup is enough to copy the result out.
        super(base.getGroup(), base.category(), base.getResultItem(RegistryAccess.EMPTY), base.getIngredients());
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        if (!super.matches(input, level)) {
            return false;
        }

        for (var stack : input.items()) {
            if (stack.is(PredatorItems.GAUNTLET.get()) && !isEmptyAndSafe(stack)) {
                return false;
            }
        }

        return true;
    }

    /** Nothing stored in it, and not armed or counting down. */
    private static boolean isEmptyAndSafe(ItemStack gauntlet) {
        var contents = gauntlet.get(PredatorDataComponents.GAUNTLET_CONTENTS.get());

        if (contents != null && contents.nonEmptyItems().iterator().hasNext()) {
            return false;
        }

        return !GauntletSelfDestruct.isArmed(gauntlet) && !GauntletSelfDestruct.isCounting(gauntlet);
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return PredatorRecipeSerializers.EMPTY_GAUNTLET.get();
    }

    /** Reads and writes exactly like a vanilla shapeless recipe - only the type id differs. */
    public static class Serializer implements RecipeSerializer<EmptyGauntletRecipe> {

        private static final MapCodec<EmptyGauntletRecipe> CODEC = RecipeSerializer.SHAPELESS_RECIPE.codec()
            .xmap(EmptyGauntletRecipe::new, recipe -> recipe);

        private static final StreamCodec<RegistryFriendlyByteBuf, EmptyGauntletRecipe> STREAM_CODEC =
            RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(EmptyGauntletRecipe::new, recipe -> recipe);

        @Override
        public @NotNull MapCodec<EmptyGauntletRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, EmptyGauntletRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
