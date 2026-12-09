package com.predator.fabric.data.recipe.impl;

import com.blib.fabric.data.recipe.builder.RecipeBuilder;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.world.item.Items;

/**
 * Crafting for the cloaking device, as an ordinary shaped recipe a data pack can override. Two nether stars and a
 * conduit is deliberately steep: the cloak hides you from every mob that hunts by sight.
 */
public class CloakRecipeProvider {

    public static void provide(RecipeBuilder builder) {
        builder.shaped()
            .withCategory(RecipeCategory.TOOLS)
            .define('V', PredatorItems.VERITANIUM_SHARD)
            .define('N', Items.NETHER_STAR)
            .define('C', Items.CONDUIT)
            .pattern("VVV")
            .pattern("NCN")
            .pattern("VVV")
            .into(1, PredatorItems.CLOAKING_DEVICE);
    }
}
