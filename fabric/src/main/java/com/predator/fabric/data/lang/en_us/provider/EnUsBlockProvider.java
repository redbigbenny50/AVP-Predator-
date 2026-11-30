package com.predator.fabric.data.lang.en_us.provider;

import com.predator.Predator;
import com.predator.common.registry.init.PredatorBlocks;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.world.level.block.Block;

import java.util.HashSet;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class EnUsBlockProvider {

    private static final HashSet<Block> TOUCHED_ENTRIES = new HashSet<>();

    public static final Consumer<FabricLanguageProvider.TranslationBuilder> CONSUMER = builder -> {
        addBlock(builder, PredatorBlocks.TRIP_MINE_BLOCK, "Trip Mine");
        addBlock(builder, PredatorBlocks.VERITANIUM_BLOCK, "Veritanium Block");
        addBlock(builder, PredatorBlocks.GAUNTLET_BLOCK, "Wrist Gauntlet");
        addBlock(builder, PredatorBlocks.SKINNED_CORPSE, "Skinned Corpse");
        addBlock(builder, PredatorBlocks.YAUTJA_BLOOD, "Yautja Blood");

        // Nov 7 - the Wright Table and its furniture.
        addBlock(builder, com.predator.common.gameplay.wright.WrightBlocks.WRIGHT_TABLE, "Wright Table");
        addBlock(builder, com.predator.common.gameplay.wright.WrightBlocks.MASON_TABLE, "Mason Table");
        addBlock(builder, com.predator.common.gameplay.wright.WrightBlocks.METALSMITH_TABLE, "Metalsmith Table");
        addBlock(builder, com.predator.common.gameplay.wright.WrightBlocks.ARMORER_TABLE, "Armorer Table");
        addBlock(builder, com.predator.common.gameplay.gatherer.GathererBlocks.GATHERER_STATION, "Gatherer Station");
        // Nov 10 - the ovomorph pedestal.
        addBlock(builder, com.predator.common.gameplay.pedestal.PedestalBlocks.OVOMORPH_PEDESTAL, "Ovomorph Pedestal");
        // Nov 8 - the Mason's 40 statues.
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.GUARDIAN_STATUE),
            "Guardian Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.ROARING_STATUE),
            "Roaring Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.KNEELING_STATUE),
            "Kneeling Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.BATTLEAXE_HUNTER_STATUE),
            "Battleaxe Hunter Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.ARCHER_STATUE),
            "Archer Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.SENTINEL_STATUE),
            "Sentinel Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.TROPHY_BEARER_STATUE),
            "Trophy Bearer Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.SPEAR_THROWER_STATUE),
            "Spear Thrower Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.ELDER_STATUE),
            "Elder Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.CASTER_HUNTER_STATUE),
            "Caster Hunter Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.BIOMASK_BUST),
            "Biomask Bust"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.UNMASKED_BUST),
            "Unmasked Bust"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.ELDER_BUST),
            "Elder Bust"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.CHAMPION_BUST),
            "Champion Bust"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.CHOSEN_STATUE),
            "The Chosen Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.SHAMAN_STATUE),
            "Shaman Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.WORSHIPPER_WARRIOR_STATUE),
            "Worshipper Warrior Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.XENO_WARRIOR_STATUE),
            "Xeno Warrior Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.XENO_DRONE_STATUE),
            "Xeno Drone Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.QUEEN_BUST),
            "Xeno Queen Bust"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.FACEHUGGER_IDOL),
            "Facehugger Idol"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.CREEPER_STATUE),
            "Creeper Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.ZOMBIE_STATUE),
            "Zombie Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.SKELETON_STATUE),
            "Skeleton Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.SPIDER_STATUE),
            "Spider Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.ENDERMAN_STATUE),
            "Enderman Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.PILLAGER_STATUE),
            "Pillager Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.VINDICATOR_STATUE),
            "Vindicator Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.RAVAGER_STATUE),
            "Ravager Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.PIGLIN_BRUTE_STATUE),
            "Piglin Brute Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.IRON_GOLEM_STATUE),
            "Iron Golem Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.WARDEN_STATUE),
            "Warden Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.WITHER_BUST),
            "Wither Bust"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.ELDER_GUARDIAN_STATUE),
            "Elder Guardian Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.POLAR_BEAR_STATUE),
            "Polar Bear Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.OCELOT_STATUE),
            "Ocelot Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.PARROT_STATUE),
            "Parrot Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.PANDA_STATUE),
            "Panda Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.WOLF_STATUE),
            "Wolf Statue"
        );
        addBlock(
            builder,
            com.predator.common.gameplay.statue.StatueBlocks.get(com.predator.common.gameplay.statue.StatueKind.VILLAGER_STATUE),
            "Villager Statue"
        );
        // Nov 8 - the arena.
        addBlock(builder, com.predator.common.gameplay.arena.ArenaBlocks.ARENA_ALTAR, "Arena Altar");
        addBlock(builder, com.predator.common.gameplay.arena.ArenaBlocks.ARENA_TOTEM, "Arena Totem");
        // Nov 8 - the Butcher's feast platter.
        addBlock(builder, com.predator.common.gameplay.workstation.WorkstationBlocks.HUNTERS_FEAST, "Hunter's Feast");
        addBlock(builder, com.predator.common.gameplay.wright.display.DisplayBlocks.SKULL_RACK, "Head Rack");
        addBlock(builder, com.predator.common.gameplay.wright.display.DisplayBlocks.BIOMASK_STAND, "Biomask Stand");
        addBlock(builder, com.predator.common.gameplay.wright.display.DisplayBlocks.WEAPON_RACK, "Yautja Weapon Rack");
        addBlock(builder, com.predator.common.gameplay.wright.display.DisplayBlocks.CROSSED_COMBISTICKS, "Crossed Combisticks");
        addBlock(builder, com.predator.common.gameplay.wright.display.DisplayBlocks.GAUNTLET_RELIC, "Gauntlet Relic");
        addBlock(builder, com.predator.common.gameplay.wright.display.DisplayBlocks.BATTLEAXE_STAND, "Battleaxe Stand");
        addBlock(builder, com.predator.common.gameplay.wright.display.DisplayBlocks.HAND_CASTER_SHRINE, "Hand Caster Shrine");
        for (var skin : com.predator.common.gameplay.wright.display.Skin.values()) {
            addBlock(builder, com.predator.common.gameplay.wright.display.DisplayBlocks.skin(skin), skin.displayName());
        }

        // Nov 7 - the dye liquids and dye cauldrons.
        for (var color : net.minecraft.world.item.DyeColor.values()) {
            var name = java.util.Arrays.stream(color.getName().split("_"))
                .map(word -> word.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + word.substring(1))
                .collect(java.util.stream.Collectors.joining(" "));
            addBlock(builder, com.predator.common.gameplay.dye.DyeBlocks.liquid(color), name + " Dye");
            addBlock(builder, com.predator.common.gameplay.dye.DyeBlocks.cauldron(color), name + " Dye Cauldron");
        }

        // Nov 7 - xeno skull trophies (the wall skull shares the floor skull's name) and their stands.
        for (var caste : com.predator.common.gameplay.wright.skull.XenoSkullCaste.values()) {
            addBlock(builder, com.predator.common.gameplay.wright.skull.XenoSkulls.floor(caste), caste.fullName());
            addBlock(builder, com.predator.common.gameplay.wright.skull.XenoSkulls.wall(caste), caste.fullName());
        }

        for (var size : com.predator.common.gameplay.wright.skull.TrophyStandSize.values()) {
            var name = size.id().substring(0, 1).toUpperCase(java.util.Locale.ROOT) + size.id().substring(1);
            addBlock(builder, com.predator.common.gameplay.wright.skull.XenoSkulls.stand(size), name + " Skull Stand");
        }
        for (var holder : com.predator.common.gameplay.wright.piece.StonePieces.ALL) {
            addBlock(builder, holder, com.predator.common.gameplay.wright.piece.StonePieces.NAMES.get(holder.getPath()));
        }
        addBlock(builder, com.predator.common.gameplay.wright.WrightBlocks.SPINE_TROPHY, "Spine Trophy");
        addBlock(builder, com.predator.common.gameplay.wright.WrightBlocks.WARRIOR_MASK_WALL, "Warrior Mask Wall");
        addBlock(builder, com.predator.common.gameplay.wright.WrightBlocks.BLOODING_STONE, "Blooding Stone");
        addBlock(builder, com.predator.common.gameplay.wright.WrightBlocks.HUNT_TALLY_BOARD, "Hunt Tally Board");
        addBlock(builder, com.predator.common.gameplay.wright.WrightBlocks.PELT_HANGING, "Pelt Hanging");
        addBlock(builder, com.predator.common.gameplay.wright.WrightBlocks.HONOUR_BANNER, "Honour Banner");
        addBlock(builder, com.predator.common.gameplay.wright.WrightBlocks.CHAMPIONS_PEDESTAL, "Champion's Pedestal");
        addBlock(builder, com.predator.common.gameplay.wright.WrightBlocks.NECKLACE_STAND, "Necklace Stand");

        // Oct 11 - the village stone set.
        addFamily(builder, PredatorBlocks.RED_VILLAGE_STONE, "Red Village Stone", "Red Village Stone");
        addFamily(builder, PredatorBlocks.RED_VILLAGE_BRICKS, "Red Village Bricks", "Red Village Brick");
        addFamily(builder, PredatorBlocks.RED_VILLAGE_SMALL_BRICKS, "Red Village Small Bricks", "Red Village Small Brick");
        addFamily(builder, PredatorBlocks.RED_VILLAGE_ROUGH_BRICKS, "Red Village Rough Bricks", "Red Village Rough Brick");
        addFamily(builder, PredatorBlocks.RED_VILLAGE_TILES, "Red Village Tiles", "Red Village Tile");
        addFamily(builder, PredatorBlocks.RED_VILLAGE_POLISHED, "Polished Red Village Stone", "Polished Red Village Stone");

        for (var i = 0; i < PredatorBlocks.GLYPHS.size(); i++) {
            addBlock(builder, PredatorBlocks.GLYPHS.get(i), "Red Village Glyph Stone " + (i + 1));
        }

        // The grey village stone.
        addFamily(builder, PredatorBlocks.GREY_VILLAGE_STONE, "Grey Village Stone", "Grey Village Stone");
        addFamily(builder, PredatorBlocks.GREY_VILLAGE_POLISHED, "Polished Grey Village Stone", "Polished Grey Village Stone");
        addFamily(builder, PredatorBlocks.GREY_VILLAGE_BRICKS, "Grey Village Bricks", "Grey Village Brick");
        addFamily(builder, PredatorBlocks.GREY_VILLAGE_SMALL_BRICKS, "Grey Village Small Bricks", "Grey Village Small Brick");
        addFamily(builder, PredatorBlocks.GREY_VILLAGE_ROUGH_BRICKS, "Grey Village Rough Bricks", "Grey Village Rough Brick");
        addFamily(builder, PredatorBlocks.GREY_VILLAGE_TILES, "Grey Village Tiles", "Grey Village Tile");

        for (var i = 0; i < PredatorBlocks.CHISELED.size(); i++) {
            var name = PredatorBlocks.CHISELED_NAMES.get(i);
            addBlock(
                builder,
                PredatorBlocks.CHISELED.get(i),
                "Chiseled Grey Village Stone (" + Character.toUpperCase(name.charAt(0)) + name.substring(1) + ")"
            );
        }

        addBlock(builder, PredatorBlocks.GREY_VILLAGE_PILLAR, "Grey Village Pillar");

        for (var i = 0; i < PredatorBlocks.BORDERS.size(); i++) {
            var name = PredatorBlocks.BORDER_NAMES.get(i);
            addBlock(
                builder,
                PredatorBlocks.BORDERS.get(i),
                "Grey Village " + Character.toUpperCase(name.charAt(0)) + name.substring(1) + " Border"
            );
        }

        var missingEntries = PredatorBlocks.REGISTRY.computeMissingEntries(TOUCHED_ENTRIES);

        if (!missingEntries.isEmpty()) {
            var unhandledBlocksStrings = String.join("\n", missingEntries.stream().map(Block::getDescriptionId).toList());

            Predator.LOGGER.error(
                "Detected {} unhandled entries. Entries:\n{}",
                missingEntries.size(),
                unhandledBlocksStrings
            );

            throw new IllegalStateException(
                "Block translation did not complete successfully - there are unhandled blocks that need to be handled."
            );
        }
    };

    /** The base under its own name, the variants as "{@code variantName} Slab / Stairs / Wall". */
    private static void addFamily(
        FabricLanguageProvider.TranslationBuilder builder,
        PredatorBlocks.StoneFamily family,
        String baseName,
        String variantName
    ) {
        addBlock(builder, family.base(), baseName);
        addBlock(builder, family.slab(), variantName + " Slab");
        addBlock(builder, family.stairs(), variantName + " Stairs");
        addBlock(builder, family.wall(), variantName + " Wall");
    }

    private static void addBlock(
        FabricLanguageProvider.TranslationBuilder translationBuilder,
        Supplier<? extends Block> blockSupplier,
        String value
    ) {
        addBlock(translationBuilder, blockSupplier.get(), value);
    }

    private static void addBlock(FabricLanguageProvider.TranslationBuilder translationBuilder, Block block, String value) {
        TOUCHED_ENTRIES.add(block);
        translationBuilder.add(block, value);
    }
}
