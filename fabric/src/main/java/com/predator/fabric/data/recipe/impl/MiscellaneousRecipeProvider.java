package com.predator.fabric.data.recipe.impl;

import com.blib.fabric.data.recipe.builder.RecipeBuilder;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.world.item.Items;

public class MiscellaneousRecipeProvider {

    public static void provide(RecipeBuilder builder) {
        // The net: a checker of veritanium shards (corners and centre), reading as the mesh it makes. Yields 2.
        builder.shaped()
            .withCategory(RecipeCategory.COMBAT)
            .define('V', PredatorItems.VERITANIUM_SHARD)
            .pattern("V V")
            .pattern(" V ")
            .pattern("V V")
            .into(2, PredatorItems.NET);

        // Veritanium arrow: the vanilla arrow recipe with a shard for the tip. Makes 4.
        builder.shaped()
            .withCategory(RecipeCategory.COMBAT)
            .define('V', PredatorItems.VERITANIUM_SHARD)
            .define('S', Items.STICK)
            .define('F', Items.FEATHER)
            .pattern("V")
            .pattern("S")
            .pattern("F")
            .into(4, PredatorItems.VERITANIUM_ARROW);

        // Plasma shuriken: veritanium shards around a plasma core. Makes 8.
        builder.shaped()
            .withCategory(RecipeCategory.COMBAT)
            .define('V', PredatorItems.VERITANIUM_SHARD)
            .define('C', PredatorItems.PLASMA_CORE)
            .pattern("VVV")
            .pattern("VCV")
            .pattern("VVV")
            .into(8, PredatorItems.PLASMA_SHURIKEN);

        // Trip mine: TNT armed with veritanium shards. Makes 3. (The recipe had no provider left, only a stale
        // generated file that a clean datagen run would have deleted.)
        builder.shaped()
            .withCategory(RecipeCategory.COMBAT)
            .define('V', PredatorItems.VERITANIUM_SHARD)
            .define('T', Items.TNT)
            .pattern(" V ")
            .pattern(" T ")
            .pattern("V V")
            .into(3, com.predator.common.registry.init.item.PredatorBlockItems.TRIP_MINE_BLOCK);

        // Breaking a gauntlet down gives its plasma core: hand-written in
        // data/avp_predator/recipe/plasma_core_from_gauntlet.json (avp_predator:empty_gauntlet), which takes only an
        // empty, unarmed gauntlet. A plain shapeless recipe deleted everything stored in it.

        // ---------------------------------------------------------------- veritanium scrap
        // Nine shards make one scrap.
        builder.shaped()
            .withCategory(RecipeCategory.MISC)
            .define('V', PredatorItems.VERITANIUM_SHARD)
            .pattern("VVV")
            .pattern("VVV")
            .pattern("VVV")
            .into(1, PredatorItems.VERITANIUM_SCRAP);

        // And one scrap back into nine shards. Named, or it would claim the shard's own recipe id.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_veritanium_scrap")
            .requires(1, PredatorItems.VERITANIUM_SCRAP)
            .into(9, PredatorItems.VERITANIUM_SHARD);

        // The Hunter's Journal: a mud block and a book.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .requires(1, Items.MUD)
            .requires(1, Items.BOOK)
            .into(1, PredatorItems.HUNTERS_JOURNAL);

        // The Veritanium Block: nine ingots, and nine back. The ingot itself has no recipe.
        builder.shaped()
            .withCategory(RecipeCategory.BUILDING_BLOCKS)
            .define('V', PredatorItems.VERITANIUM_INGOT)
            .pattern("VVV")
            .pattern("VVV")
            .pattern("VVV")
            .into(1, com.predator.common.registry.init.item.PredatorBlockItems.VERITANIUM_BLOCK);

        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_veritanium_block")
            .requires(1, com.predator.common.registry.init.item.PredatorBlockItems.VERITANIUM_BLOCK)
            .into(9, PredatorItems.VERITANIUM_INGOT);

        // Veritanium pickaxe: vanilla's pickaxe shape with scrap.
        builder.shaped()
            .withCategory(RecipeCategory.TOOLS)
            .define('X', PredatorItems.VERITANIUM_SCRAP)
            .define('#', Items.STICK)
            .pattern("XXX")
            .pattern(" # ")
            .pattern(" # ")
            .into(1, PredatorItems.VERITANIUM_PICKAXE);

        // Veritanium shovel: one scrap over two sticks. One column wide, so any column works, as vanilla's does.
        builder.shaped()
            .withCategory(RecipeCategory.TOOLS)
            .define('X', PredatorItems.VERITANIUM_SCRAP)
            .define('#', Items.STICK)
            .pattern("X")
            .pattern("#")
            .pattern("#")
            .into(1, PredatorItems.VERITANIUM_SHOVEL);

        // Veritanium hoe: vanilla's hoe shape with scrap.
        builder.shaped()
            .withCategory(RecipeCategory.TOOLS)
            .define('X', PredatorItems.VERITANIUM_SCRAP)
            .define('#', Items.STICK)
            .pattern("XX")
            .pattern(" #")
            .pattern(" #")
            .into(1, PredatorItems.VERITANIUM_HOE);

        // ---------------------------------------------------------------- weapon breakdown
        // The weapon alone in the grid breaks down by size into all scrap or all shards (one result per recipe), always
        // less than it cost. Each is named "<result>_from_<weapon>" to avoid colliding with the scrap/shard recipes.

        // veritanium_pickaxe: 13 veritanium shard — costs 3 scrap (27): about half back.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_veritanium_pickaxe")
            .requires(1, PredatorItems.VERITANIUM_PICKAXE)
            .into(13, PredatorItems.VERITANIUM_SHARD);

        // veritanium_hoe: 1 veritanium scrap — costs 2 scrap (18): half back.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_veritanium_hoe")
            .requires(1, PredatorItems.VERITANIUM_HOE)
            .into(1, PredatorItems.VERITANIUM_SCRAP);

        // veritanium_shovel: 4 veritanium shard — costs 1 scrap (9): about half back.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_veritanium_shovel")
            .requires(1, PredatorItems.VERITANIUM_SHOVEL)
            .into(4, PredatorItems.VERITANIUM_SHARD);

        // chain_whip: 1 veritanium shard — costs 3 shards: a third back.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_chain_whip")
            .requires(1, PredatorItems.CHAIN_WHIP)
            .into(1, PredatorItems.VERITANIUM_SHARD);

        // shuriken: 1 veritanium shard — costs 1 shard + a quarter of an iron ingot: the shard back, the iron lost.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_shuriken")
            .requires(1, PredatorItems.SHURIKEN)
            .into(1, PredatorItems.VERITANIUM_SHARD);

        // plasma_shuriken: 1 veritanium shard — costs 1 shard + an eighth of a plasma core: the shard back, no core.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_plasma_shuriken")
            .requires(1, PredatorItems.PLASMA_SHURIKEN)
            .into(1, PredatorItems.VERITANIUM_SHARD);

        // battleaxe: 22 veritanium shard — drop-only; large, two-handed.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_battleaxe")
            .requires(1, PredatorItems.BATTLEAXE)
            .into(22, PredatorItems.VERITANIUM_SHARD);

        // combi_stick: 2 veritanium scrap — drop-only; large, two-handed.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_combi_stick")
            .requires(1, PredatorItems.COMBI_STICK)
            .into(2, PredatorItems.VERITANIUM_SCRAP);

        // veritanium_axe: 13 veritanium shard — drop-only; medium, axe-sized like the pickaxe.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_veritanium_axe")
            .requires(1, PredatorItems.VERITANIUM_AXE)
            .into(13, PredatorItems.VERITANIUM_SHARD);

        // veritanium_sword: 12 veritanium shard — drop-only; medium.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_veritanium_sword")
            .requires(1, PredatorItems.VERITANIUM_SWORD)
            .into(12, PredatorItems.VERITANIUM_SHARD);

        // plasma_sword: 12 veritanium shard — drop-only; medium (no core).
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_plasma_sword")
            .requires(1, PredatorItems.PLASMA_SWORD)
            .into(12, PredatorItems.VERITANIUM_SHARD);

        // veritanium_bow: 1 veritanium scrap — drop-only; medium.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_veritanium_bow")
            .requires(1, PredatorItems.VERITANIUM_BOW)
            .into(1, PredatorItems.VERITANIUM_SCRAP);

        // plasma_bow: 1 veritanium scrap — drop-only; medium (no core).
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_plasma_bow")
            .requires(1, PredatorItems.PLASMA_BOW)
            .into(1, PredatorItems.VERITANIUM_SCRAP);

        // smart_disc: 6 veritanium shard — drop-only; small.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_smart_disc")
            .requires(1, PredatorItems.SMART_DISC)
            .into(6, PredatorItems.VERITANIUM_SHARD);

        // A hand caster also breaks down into its plasma core. Named, or it would collide on the id "plasma_core".
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_hand_caster")
            .requires(1, PredatorItems.HAND_CASTER)
            .into(1, PredatorItems.PLASMA_CORE);

        // The Cloaking Device breaks down into its plasma core, like the caster.
        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .withCustomName(name -> name + "_from_cloaking_device")
            .requires(1, PredatorItems.CLOAKING_DEVICE)
            .into(1, PredatorItems.PLASMA_CORE);

        // Shuriken: an iron ingot in the centre with a shard on each side, corners empty, like a throwing star.
        builder.shaped()
            .withCategory(RecipeCategory.COMBAT)
            .define('V', PredatorItems.VERITANIUM_SHARD)
            .define('I', Items.IRON_INGOT)
            .pattern(" V ")
            .pattern("VIV")
            .pattern(" V ")
            .into(4, PredatorItems.SHURIKEN);

        // The chain whip: three veritanium shards in a column, shaped so it reads as the chain it makes.
        builder.shaped()
            .withCategory(RecipeCategory.COMBAT)
            .define('V', PredatorItems.VERITANIUM_SHARD)
            .pattern("V")
            .pattern("V")
            .pattern("V")
            .into(1, PredatorItems.CHAIN_WHIP);

        // No recipe for the veritanium whip, only the chain whip. Its old generated recipe and unlock advancement must
        // be deleted by hand; datagen does not remove them.

        // Two shards stacked over an iron ingot — a column, so it reads as the dart it makes.
        builder.shaped()
            .withCategory(RecipeCategory.COMBAT)
            .define('V', PredatorItems.VERITANIUM_SHARD)
            .define('I', Items.IRON_INGOT)
            .pattern("V")
            .pattern("V")
            .pattern("I")
            .into(8, PredatorItems.VERITANIUM_DART);

        // Shard, fire charge, shard — the same column as the dart with the payload in the middle.
        builder.shaped()
            .withCategory(RecipeCategory.COMBAT)
            .define('V', PredatorItems.VERITANIUM_SHARD)
            .define('F', Items.FIRE_CHARGE)
            .pattern("V")
            .pattern("F")
            .pattern("V")
            .into(8, PredatorItems.FIRE_PELLET);

        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            .requires(9, PredatorItems.PREDATOR_MUSIC_DISC_1_FRAGMENT)
            .into(1, PredatorItems.PREDATOR_MUSIC_DISC_1);

        builder.shapeless()
            .withCategory(RecipeCategory.MISC)
            // Items.MUD, not Blocks.MUD: the block's item is the mud bucket itself (see MudBucketItem).
            .requires(1, Items.MUD)
            .requires(1, Items.BUCKET)
            .into(1, PredatorItems.MUD_BUCKET);

        // "Water bucket + dirt -> mud bucket" is hand-written in
        // data/avp_predator/recipe/mud_bucket_from_water_bucket.json
        // (avp_predator:bucket_into_result): a vanilla shapeless recipe would leave the empty bucket in the grid.
    }
}
