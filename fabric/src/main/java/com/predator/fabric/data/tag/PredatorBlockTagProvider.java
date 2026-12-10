package com.predator.fabric.data.tag;

import com.predator.common.registry.init.PredatorBlocks;
import com.predator.common.registry.tag.PredatorBlockTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.BlockTags;

import java.util.concurrent.CompletableFuture;

public class PredatorBlockTagProvider extends FabricTagProvider.BlockTagProvider {

    public PredatorBlockTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> completableFuture) {
        super(output, completableFuture);
    }

    /** A block tag in another mod's namespace, built from strings so that mod's classes are never touched. */
    private static net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> foreignBlockTag(String namespace, String path) {
        return net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.BLOCK,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(namespace, path)
        );
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE)
            .add(
                PredatorBlocks.TRIP_MINE_BLOCK.get(),
                PredatorBlocks.GAUNTLET_BLOCK.get()
            );

        // The placed gauntlet takes any pickaxe: hardness 40 is the whole gate (~10 s with iron).
        // Yautja leave these alone. The blacklist's code rules already cover metal, containers, doors and avp_human;
        // add anything else here, one .add(...) each.
        var unbreakable = getOrCreateTagBuilder(PredatorBlockTags.YAUTJA_UNBREAKABLE);

        // The Veritanium Block: yautja and aliens can't break it (dig blacklist, harbinger kick / queen ram), it is
        // acid-proof against every strain, needs a diamond pickaxe to drop, and muffles sound like wool. avp_alien tags
        // are named by string, so avp_alien isn't needed.
        var veritaniumBlock = PredatorBlocks.VERITANIUM_BLOCK.get();
        unbreakable.add(veritaniumBlock);
        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE).add(veritaniumBlock);
        getOrCreateTagBuilder(BlockTags.NEEDS_DIAMOND_TOOL).add(veritaniumBlock);
        getOrCreateTagBuilder(BlockTags.OCCLUDES_VIBRATION_SIGNALS).add(veritaniumBlock);
        getOrCreateTagBuilder(BlockTags.DAMPENS_VIBRATIONS).add(veritaniumBlock);
        getOrCreateTagBuilder(foreignBlockTag("avp_alien", "acid_immune")).add(veritaniumBlock);
        getOrCreateTagBuilder(foreignBlockTag("avp_alien", "irradiated_acid_immune")).add(veritaniumBlock);
        getOrCreateTagBuilder(foreignBlockTag("avp_alien", "nether_acid_immune")).add(veritaniumBlock);
        getOrCreateTagBuilder(foreignBlockTag("avp_alien", "xenomorph_immune")).add(veritaniumBlock);
        getOrCreateTagBuilder(foreignBlockTag("avp_alien", "harbinger_unbreakable")).add(veritaniumBlock);

        // The village blocks are protected: no yautja digs through its own village.
        PredatorBlocks.VILLAGE_BLOCKS.forEach(block -> unbreakable.add(block.get()));

        // Mined like stone bricks: any pickaxe.
        var pickaxe = getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE);
        PredatorBlocks.VILLAGE_BLOCKS.forEach(block -> pickaxe.add(block.get()));

        // The Wright Table and its stone furniture take a pickaxe; its wooden furniture an axe.
        pickaxe.add(com.predator.common.gameplay.wright.WrightBlocks.WRIGHT_TABLE.get());
        pickaxe.add(com.predator.common.gameplay.gatherer.GathererBlocks.GATHERER_STATION.get());
        // The arena altar and totems.
        pickaxe.add(com.predator.common.gameplay.arena.ArenaBlocks.ARENA_ALTAR.get());
        pickaxe.add(com.predator.common.gameplay.arena.ArenaBlocks.ARENA_TOTEM.get());
        // The Mason's statues (they need a pickaxe to drop, like stone bricks).
        com.predator.common.gameplay.statue.StatueBlocks.ALL.forEach(block -> pickaxe.add(block.get()));
        // The ovomorph pedestal and the stone display pieces.
        pickaxe.add(com.predator.common.gameplay.pedestal.PedestalBlocks.OVOMORPH_PEDESTAL.get());
        pickaxe.add(com.predator.common.gameplay.wright.display.DisplayBlocks.BIOMASK_STAND.get());
        pickaxe.add(com.predator.common.gameplay.wright.display.DisplayBlocks.CROSSED_COMBISTICKS.get());
        pickaxe.add(com.predator.common.gameplay.wright.display.DisplayBlocks.GAUNTLET_RELIC.get());
        pickaxe.add(com.predator.common.gameplay.wright.display.DisplayBlocks.BATTLEAXE_STAND.get());
        pickaxe.add(com.predator.common.gameplay.wright.display.DisplayBlocks.HAND_CASTER_SHRINE.get());
        var axeTool = getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_AXE);
        axeTool.add(com.predator.common.gameplay.wright.display.DisplayBlocks.SKULL_RACK.get());
        axeTool.add(com.predator.common.gameplay.wright.display.DisplayBlocks.WEAPON_RACK.get());
        for (var skin : com.predator.common.gameplay.wright.display.Skin.values()) {
            axeTool.add(com.predator.common.gameplay.wright.display.DisplayBlocks.skin(skin).get());
        }
        com.predator.common.gameplay.wright.WrightBlocks.MINEABLE_PICKAXE.forEach(block -> pickaxe.add(block.get()));
        com.predator.common.gameplay.wright.piece.StonePieces.MINEABLE_PICKAXE.forEach(block -> pickaxe.add(block.get()));

        // Every Wright bed counts as a bed for the tribe.
        var worshipperBeds = getOrCreateTagBuilder(com.predator.common.registry.tag.PredatorBlockTags.WORSHIPPER_BEDS);
        com.predator.common.gameplay.wright.piece.StonePieces.BEDS.forEach(block -> worshipperBeds.add(block.get()));
        for (var size : com.predator.common.gameplay.wright.skull.TrophyStandSize.values()) {
            pickaxe.add(com.predator.common.gameplay.wright.skull.XenoSkulls.stand(size).get());
        }
        // Dye cauldrons copy the vanilla cauldron, which needs a pickaxe to drop: without this tag no tool counted, so
        // breaking one destroyed the player's cauldron.
        for (var color : net.minecraft.world.item.DyeColor.values()) {
            pickaxe.add(com.predator.common.gameplay.dye.DyeBlocks.cauldron(color).get());
        }
        var axe = getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_AXE);
        com.predator.common.gameplay.wright.WrightBlocks.MINEABLE_AXE.forEach(block -> axe.add(block.get()));
        com.predator.common.gameplay.wright.piece.StonePieces.MINEABLE_AXE.forEach(block -> axe.add(block.get()));

        // Village blocks are as hard as steel (iron pickaxe) and take acid three times longer, like avp_human's
        // composite. Both acid tags are named by string, so neither sibling mod is needed.
        var ironTool = getOrCreateTagBuilder(BlockTags.NEEDS_IRON_TOOL);
        var acidResistant = getOrCreateTagBuilder(foreignBlockTag("avp_human", "acid_resistant_3x"));
        var gigeresqueAcidResistant = getOrCreateTagBuilder(foreignBlockTag("gigeresque", "acid_resistant"));

        PredatorBlocks.VILLAGE_BLOCKS.forEach(block -> {
            ironTool.add(block.get());
            acidResistant.add(block.get());
            gigeresqueAcidResistant.add(block.get());
        });

        var slabs = getOrCreateTagBuilder(BlockTags.SLABS);
        var stairs = getOrCreateTagBuilder(BlockTags.STAIRS);
        var walls = getOrCreateTagBuilder(BlockTags.WALLS);

        PredatorBlocks.VILLAGE_FAMILIES.forEach(family -> {
            slabs.add(family.slab().get());
            stairs.add(family.stairs().get());
            walls.add(family.wall().get());
        });

        getOrCreateTagBuilder(PredatorBlockTags.XENOMORPH_THREAT_BLOCKS)
            .add(PredatorBlocks.GAUNTLET_BLOCK.get());

        getOrCreateTagBuilder(BlockTags.NEEDS_IRON_TOOL)
            .add(
                PredatorBlocks.TRIP_MINE_BLOCK.get()
            );
    }
}
