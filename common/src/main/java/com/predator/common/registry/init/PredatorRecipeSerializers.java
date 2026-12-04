package com.predator.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.predator.Predator;
import com.predator.common.gameplay.item.BucketIntoResultRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** avp_predator's own recipe serializers. */
public final class PredatorRecipeSerializers {

    private static final BLibRegistry<RecipeSerializer<?>> REGISTRY = Predator.MOD.registries()
        .create(BuiltInRegistries.RECIPE_SERIALIZER);

    /** [stated] Dec 3 - shapeless crafting where the filled bucket goes into the result (the mud bucket). */
    public static final BLibHolder<RecipeSerializer<BucketIntoResultRecipe>> BUCKET_INTO_RESULT = REGISTRY.createHolder(
        "bucket_into_result",
        BucketIntoResultRecipe.Serializer::new
    );

    private PredatorRecipeSerializers() {}

    public static void initialize() {
        REGISTRY.registerAll();
    }
}
