package com.predator.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.predator.Predator;
import com.predator.common.gameplay.block.GauntletBlock;
import com.predator.common.gameplay.block.SkinnedCorpseBlock;
import com.predator.common.gameplay.block.TripMineBlock;
import com.predator.common.gameplay.block.property.PredatorBlockProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public class PredatorBlocks {

    public static final BLibRegistry<Block> REGISTRY = Predator.MOD.registries().create(BuiltInRegistries.BLOCK);

    public static final BLibHolder<Block> TRIP_MINE_BLOCK = create(
        "trip_mine",
        () -> new TripMineBlock(PredatorBlockProperties.TRIP_MINE.build().noOcclusion())
    );

    /** A gauntlet set down on the ground. No BlockItem: GauntletItem.useOn places it. */
    public static final BLibHolder<Block> GAUNTLET_BLOCK = create(
        "gauntlet",
        () -> new GauntletBlock(
            PredatorBlockProperties.GAUNTLET.build().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
        )
    );

    /**
     * A skinned body left by a yautja: a 45-slot container, only placed by a kill, the Hunter, or
     * {@code /avp_predator debug corpse}. Immovable, so a piston cannot dupe its contents.
     */
    public static final BLibHolder<Block> SKINNED_CORPSE = create(
        "skinned_corpse",
        () -> new SkinnedCorpseBlock(
            PredatorBlockProperties.SKINNED_CORPSE.build().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
        )
    );

    /**
     * The wounded Hunter's blood trail: full-bright but gives no light, no collision, breaks at a touch, drops nothing,
     * and is swept away by a piston or water.
     */
    public static final BLibHolder<com.predator.common.gameplay.block.YautjaBloodBlock> YAUTJA_BLOOD = create(
        "yautja_blood",
        () -> new com.predator.common.gameplay.block.YautjaBloodBlock(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_GREEN)
                .noCollission()
                .noOcclusion()
                .instabreak()
                .replaceable()
                .noLootTable()
                .lightLevel(state -> 0)
                .emissiveRendering((state, level, pos) -> true)
                .sound(net.minecraft.world.level.block.SoundType.HONEY_BLOCK)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
        )
    );

    /**
     * The Veritanium Block: nine Veritanium Ingots. Harder than obsidian (60 against 50) and as blast proof (1,200).
     * Needs a diamond pickaxe or better to drop; mining speeds are in VeritaniumBlock, and the acid, alien, yautja and
     * sound rules are tags.
     */
    public static final BLibHolder<Block> VERITANIUM_BLOCK = create(
        "veritanium_block",
        () -> new com.predator.common.gameplay.block.VeritaniumBlock(
            BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_GRAY)
                .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.IRON_XYLOPHONE)
                .requiresCorrectToolForDrops()
                .strength(60.0F, 1200.0F)
                .sound(net.minecraft.world.level.block.SoundType.NETHERITE_BLOCK)
        )
    );

    // ======================================================================================================== village
    // The village stone set for the yautja worshipper villages (ids are village_*). Red stone is crafted from granite,
    // andesite and diorite, and every family (slab, stairs, wall) cuts from it; yautja cannot break any of it
    // (yautja_unbreakable). Recipes, blockstates and models are hand-written resources, not datagen.

    /** The base block: granite + andesite + diorite in a crafting table. Everything else cuts from it. */
    public static final StoneFamily RED_VILLAGE_STONE = family("village_red_stone", "village_red_stone");

    public static final StoneFamily RED_VILLAGE_BRICKS = family("village_red_bricks", "village_red_brick");

    public static final StoneFamily RED_VILLAGE_SMALL_BRICKS = family("village_red_small_bricks", "village_red_small_brick");

    public static final StoneFamily RED_VILLAGE_ROUGH_BRICKS = family("village_red_rough_bricks", "village_red_rough_brick");

    public static final StoneFamily RED_VILLAGE_TILES = family("village_red_tiles", "village_red_tile");

    /** Polished red stone; also the glyph blocks' top and bottom. */
    public static final StoneFamily RED_VILLAGE_POLISHED = family("village_red_stone_polished", "village_red_stone_polished");

    /**
     * The red glyph blocks, {@code village_red_glyph_1} to {@code _5}: one glyph per side (north, east, south, west),
     * 1-4, 5-8, 9-12, 13-16, and the fifth block 17, 18, 17, 18, with polished red on top and bottom. Each turns to
     * face whoever places it.
     */
    public static final List<BLibHolder<Block>> GLYPHS = createGlyphs(5);

    // The grey village stone: the red recipe plus cobblestone (4), or one red stone plus one cobblestone (1). Same
    // families as the red plus polished, and chiseled faces in place of glyphs. Everything cuts from grey stone.

    /** The grey base block. */
    public static final StoneFamily GREY_VILLAGE_STONE = family("village_stone", "village_stone");

    public static final StoneFamily GREY_VILLAGE_POLISHED = family("village_polished", "village_polished");

    public static final StoneFamily GREY_VILLAGE_BRICKS = family("village_bricks", "village_brick");

    public static final StoneFamily GREY_VILLAGE_SMALL_BRICKS = family("village_small_bricks", "village_small_brick");

    public static final StoneFamily GREY_VILLAGE_ROUGH_BRICKS = family("village_rough_bricks", "village_rough_brick");

    public static final StoneFamily GREY_VILLAGE_TILES = family("village_tiles", "village_tile");

    /**
     * The chiseled grey blocks, {@code village_chiseled_<name>}: four faces per block (weapon: axe, spear, sword,
     * shuriken; trophy: queen, warden, wither, dragon; yautja: mask, yautja, mask, triangle), with the circle face on
     * top and bottom.
     */
    public static final List<String> CHISELED_NAMES = List.of("weapon", "trophy", "yautja");

    /** One facing block per name in {@link #CHISELED_NAMES}, same order. Cut from grey stone. */
    public static final List<BLibHolder<Block>> CHISELED = createChiseled();

    /**
     * A column: the fluted pillar-base texture on the sides and the pillar-top square on the ends. Turns with placement
     * like a log, so it can lie on its side.
     */
    public static final BLibHolder<Block> GREY_VILLAGE_PILLAR = create(
        "village_pillar",
        () -> new net.minecraft.world.level.block.RotatedPillarBlock(villageStoneProperties())
    );

    /**
     * Border blocks, {@code village_border_<name>}: the pattern on all four sides, polished stone on top and bottom.
     */
    public static final List<String> BORDER_NAMES = List.of("teeth", "swirl");

    /** One border block per name in {@link #BORDER_NAMES}, same order. Cut from grey stone. */
    public static final List<BLibHolder<Block>> BORDERS = BORDER_NAMES.stream()
        .map(name -> create("village_border_" + name, () -> new Block(villageStoneProperties())))
        .toList();

    /** The red families, base first. */
    public static final List<StoneFamily> RED_VILLAGE_FAMILIES = List.of(
        RED_VILLAGE_STONE,
        RED_VILLAGE_BRICKS,
        RED_VILLAGE_SMALL_BRICKS,
        RED_VILLAGE_ROUGH_BRICKS,
        RED_VILLAGE_TILES,
        RED_VILLAGE_POLISHED
    );

    /** The grey families, base first. */
    public static final List<StoneFamily> GREY_VILLAGE_FAMILIES = List.of(
        GREY_VILLAGE_STONE,
        GREY_VILLAGE_POLISHED,
        GREY_VILLAGE_BRICKS,
        GREY_VILLAGE_SMALL_BRICKS,
        GREY_VILLAGE_ROUGH_BRICKS,
        GREY_VILLAGE_TILES
    );

    /** Every family of both stones, red first. */
    public static final List<StoneFamily> VILLAGE_FAMILIES = java.util.stream.Stream.concat(
        RED_VILLAGE_FAMILIES.stream(),
        GREY_VILLAGE_FAMILIES.stream()
    ).toList();

    /**
     * Every village block in creative-tab order: the red families (base, slab, stairs, wall) and glyphs, then the grey
     * families, the chiseled blocks, the pillar and the borders.
     */
    public static final List<BLibHolder<? extends Block>> VILLAGE_BLOCKS = collectVillageBlocks();

    /**
     * One stone family. {@code base} is a full cube; the variants take vanilla's shapes.
     *
     * @param base   the full block
     * @param slab   its slab
     * @param stairs its stairs
     * @param wall   its wall
     */
    public record StoneFamily(
        BLibHolder<Block> base,
        BLibHolder<SlabBlock> slab,
        BLibHolder<StairBlock> stairs,
        BLibHolder<WallBlock> wall
    ) {

        /** {@return the four blocks, base first} */
        public List<BLibHolder<? extends Block>> all() {
            return List.of(base, slab, stairs, wall);
        }
    }

    /** Village stone hardness, matching avp_human steel's 6. */
    public static final float VILLAGE_STONE_HARDNESS = 6.0F;

    /**
     * Village stone blast resistance: creepers and TNT cannot break it (each ray loses about 6 at the first block, more
     * than a power-4 blast ever starts with); a bed, charged creeper, end crystal or bigger blast can. Steel is 7,
     * stone bricks 6, obsidian 1200.
     */
    public static final float VILLAGE_STONE_BLAST_RESISTANCE = 20.0F;

    /**
     * Every village block: stone bricks' sound, map colour and pickaxe-to-drop, with the strength above. The iron
     * pickaxe requirement (minecraft:needs_iron_tool) and acid resistance (avp_human:acid_resistant_3x) are tags.
     */
    private static BlockBehaviour.Properties villageStoneProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS)
            .strength(VILLAGE_STONE_HARDNESS, VILLAGE_STONE_BLAST_RESISTANCE);
    }

    private static StoneFamily family(String basePath, String variantPrefix) {
        BLibHolder<Block> base = create(basePath, () -> new Block(villageStoneProperties()));

        return new StoneFamily(
            base,
            create(variantPrefix + "_slab", () -> new SlabBlock(villageStoneProperties())),
            // The base is created first in this registry, so it is bound by the time the stair's supplier runs.
            create(
                variantPrefix + "_stairs",
                () -> new com.predator.common.gameplay.block.PredatorStairBlock(base.get().defaultBlockState(), villageStoneProperties())
            ),
            // forceSolidOn, as vanilla's own walls do, so a wall still counts as solid for what sits on it.
            create(variantPrefix + "_wall", () -> new WallBlock(villageStoneProperties().forceSolidOn()))
        );
    }

    private static List<BLibHolder<Block>> createGlyphs(int count) {
        var glyphs = new ArrayList<BLibHolder<Block>>(count);

        for (var i = 1; i <= count; i++) {
            glyphs.add(
                create(
                    "village_red_glyph_" + i,
                    () -> new com.predator.common.gameplay.block.PredatorFacingBlock(villageStoneProperties())
                )
            );
        }

        return Collections.unmodifiableList(glyphs);
    }

    private static List<BLibHolder<Block>> createChiseled() {
        var chiseled = new ArrayList<BLibHolder<Block>>(CHISELED_NAMES.size());

        for (var name : CHISELED_NAMES) {
            chiseled.add(
                create(
                    "village_chiseled_" + name,
                    () -> new com.predator.common.gameplay.block.PredatorFacingBlock(villageStoneProperties())
                )
            );
        }

        return Collections.unmodifiableList(chiseled);
    }

    private static List<BLibHolder<? extends Block>> collectVillageBlocks() {
        var blocks = new ArrayList<BLibHolder<? extends Block>>();
        RED_VILLAGE_FAMILIES.forEach(family -> blocks.addAll(family.all()));
        blocks.addAll(GLYPHS);
        GREY_VILLAGE_FAMILIES.forEach(family -> blocks.addAll(family.all()));
        blocks.addAll(CHISELED);
        blocks.add(GREY_VILLAGE_PILLAR);
        blocks.addAll(BORDERS);
        return Collections.unmodifiableList(blocks);
    }

    private static <T extends Block> BLibHolder<T> create(String path, Supplier<T> blockSupplier) {
        return REGISTRY.createHolder(path, blockSupplier);
    }

    public static void initialize() {
        // The Wright Table and its furniture register through this same registry; loading the class queues their
        // holders before the flush below.
        com.predator.common.gameplay.wright.WrightBlocks.bootstrap();
        com.predator.common.gameplay.wright.skull.XenoSkulls.bootstrap();
        com.predator.common.gameplay.dye.DyeBlocks.bootstrap();
        com.predator.common.gameplay.gatherer.GathererBlocks.bootstrap();
        com.predator.common.gameplay.wright.display.DisplayBlocks.bootstrap();
        com.predator.common.gameplay.wright.piece.StonePieces.bootstrap();
        com.predator.common.gameplay.workstation.WorkstationBlocks.bootstrap();
        com.predator.common.gameplay.statue.StatueBlocks.bootstrap();
        com.predator.common.gameplay.arena.ArenaBlocks.bootstrap();
        com.predator.common.gameplay.pedestal.PedestalBlocks.bootstrap();
        REGISTRY.registerAll();
    }
}
