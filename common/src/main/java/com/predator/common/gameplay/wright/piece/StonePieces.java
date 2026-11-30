package com.predator.common.gameplay.wright.piece;

import com.blib.api.common.registry.v1.BLibHolder;
import com.predator.common.gameplay.wright.WrightCatalog;
import com.predator.common.gameplay.wright.WrightSet;
import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Nov 8 - the Wright Table pieces built on the shared piece block: the stone and ornate sets (Temple, Homes, Village,
 * Ornate) plus Homes I and Lights.
 * <p>
 * ⚠ GENERATED from the piece models (stone_build spec): the part lists, outline and collision boxes below come straight
 * out of the exported block models, so edit the models and re-export rather than hand-editing the numbers.
 */
public final class StonePieces {

    public enum Material {
        STONE,
        METAL,
        WOOD,
        CLOTH
    }

    /** One catalog line: the piece, its set, its GUI label and footprint, and what it costs. */
    public record Entry(
        String id,
        BLibHolder<WrightPieceBlock> block,
        WrightSet set,
        String label,
        String footprint,
        WrightCatalog.Cost[] costs
    ) {}

    private static final List<BLibHolder<WrightPieceBlock>> ALL_LIST = new ArrayList<>();

    private static final List<BLibHolder<WrightPieceBlock>> PICKAXE_LIST = new ArrayList<>();

    private static final List<BLibHolder<WrightPieceBlock>> CLOTH_LIST = new ArrayList<>();

    private static final List<BLibHolder<WrightPieceBlock>> AXE_LIST = new ArrayList<>();

    private static final List<BLibHolder<WrightPieceBlock>> STORAGE_LIST = new ArrayList<>();

    private static final List<BLibHolder<WrightPieceBlock>> BED_LIST = new ArrayList<>();

    private static final List<BLibHolder<WrightPieceBlock>> SHELF_LIST = new ArrayList<>();

    private static final List<Entry> CATALOG_LIST = new ArrayList<>();

    /** Every piece, in catalog order. */
    public static final List<BLibHolder<WrightPieceBlock>> ALL = Collections.unmodifiableList(ALL_LIST);

    /** Stone and metal pieces: mined with a pickaxe. */
    public static final List<BLibHolder<WrightPieceBlock>> MINEABLE_PICKAXE = Collections.unmodifiableList(PICKAXE_LIST);

    /** Wooden pieces: mined with an axe. */
    public static final List<BLibHolder<WrightPieceBlock>> MINEABLE_AXE = Collections.unmodifiableList(AXE_LIST);

    /** Cloth pieces (the bead curtain, cushions, the rug): broken by hand, nothing needed. */
    public static final List<BLibHolder<WrightPieceBlock>> CLOTH = Collections.unmodifiableList(CLOTH_LIST);

    /** Pieces with storage - the block entity type is valid on these. */
    public static final List<BLibHolder<WrightPieceBlock>> STORAGE = Collections.unmodifiableList(STORAGE_LIST);

    /** Pieces with display spots (the shelves) - the shelf block entity type is valid on these. */
    public static final List<BLibHolder<WrightPieceBlock>> SHELVES = Collections.unmodifiableList(SHELF_LIST);

    /** Pieces a worshipper counts as a bed (#avp_predator:worshipper_beds). */
    public static final List<BLibHolder<WrightPieceBlock>> BEDS = Collections.unmodifiableList(BED_LIST);

    public static final List<Entry> CATALOG = Collections.unmodifiableList(CATALOG_LIST);

    /** The English name of each piece, for the lang provider. */
    public static final java.util.Map<String, String> NAMES = new java.util.LinkedHashMap<>();

    public static final BLibHolder<WrightPieceBlock> JAGUAR_THRONE = piece(
        WrightSet.TEMPLE,
        "JAGUAR THRONE",
        "1X2",
        Material.STONE,
        "Jaguar Throne",
        StonePieceSpecsTemple.jaguarThrone(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 6),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 2),
        new WrightCatalog.Cost(() -> Items.EMERALD, 1)
    );

    public static final BLibHolder<WrightPieceBlock> STEPPED_ALTAR = piece(
        WrightSet.TEMPLE,
        "STEPPED ALTAR",
        "1X1",
        Material.STONE,
        "Stepped Altar",
        StonePieceSpecsTemple.steppedAltar(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 4),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> SERPENT_ARCH = piece(
        WrightSet.TEMPLE,
        "SERPENT ARCHWAY",
        "3X3",
        Material.STONE,
        "Serpent Archway",
        StonePieceSpecsTemple.serpentArch(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 8),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 8),
        new WrightCatalog.Cost(() -> Items.EMERALD, 2)
    );

    public static final BLibHolder<WrightPieceBlock> SUN_DISC = piece(
        WrightSet.TEMPLE,
        "SUN DISC",
        "WALL",
        Material.STONE,
        "Sun Disc",
        StonePieceSpecsTemple.sunDisc(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 2)
    );

    public static final BLibHolder<WrightPieceBlock> GILDED_IDOL = piece(
        WrightSet.TEMPLE,
        "GILDED IDOL",
        "1X1",
        Material.STONE,
        "Gilded Idol",
        StonePieceSpecsTemple.gildedIdol(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 4),
        new WrightCatalog.Cost(() -> Items.OBSIDIAN, 1),
        new WrightCatalog.Cost(() -> Items.EMERALD, 1)
    );

    public static final BLibHolder<WrightPieceBlock> CEREMONIAL_PILLAR = piece(
        WrightSet.TEMPLE,
        "TEMPLE PILLAR",
        "1X2",
        Material.STONE,
        "Ceremonial Pillar",
        StonePieceSpecsTemple.ceremonialPillar(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> JADE_MASK_PANEL = piece(
        WrightSet.TEMPLE,
        "JADE MASK",
        "WALL",
        Material.STONE,
        "Jade Mask Panel",
        StonePieceSpecsTemple.jadeMaskPanel(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.EMERALD, 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> SACRIFICIAL_BASIN = piece(
        WrightSet.TEMPLE,
        "BLOOD BASIN",
        "1X1",
        Material.STONE,
        "Sacrificial Basin",
        StonePieceSpecsTemple.sacrificialBasin(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 5)
    );

    public static final BLibHolder<WrightPieceBlock> OBSIDIAN_MIRROR = piece(
        WrightSet.TEMPLE,
        "OBSIDIAN MIRROR",
        "1X1",
        Material.STONE,
        "Obsidian Mirror",
        StonePieceSpecsTemple.obsidianMirror(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 2),
        new WrightCatalog.Cost(() -> Items.OBSIDIAN, 2)
    );

    public static final BLibHolder<WrightPieceBlock> GLYPH_DOORFRAME = piece(
        WrightSet.TEMPLE,
        "GLYPH DOORFRAME",
        "1X2",
        Material.STONE,
        "Glyph Doorframe",
        StonePieceSpecsTemple.glyphDoorframe(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> STONE_BED = piece(
        WrightSet.HOMES,
        "STONE BED",
        "BED",
        Material.STONE,
        "Stone Bed Platform",
        StonePieceSpecsHomes.stoneBed(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 4),
        new WrightCatalog.Cost(() -> Items.WHITE_WOOL, 2)
    );

    public static final BLibHolder<WrightPieceBlock> STONE_TABLE = piece(
        WrightSet.HOMES,
        "STONE TABLE",
        "1X1",
        Material.STONE,
        "Stone Table",
        StonePieceSpecsHomes.stoneTable(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2)
    );

    public static final BLibHolder<WrightPieceBlock> STONE_BENCH = piece(
        WrightSet.HOMES,
        "STONE BENCH",
        "1X1",
        Material.STONE,
        "Stone Bench",
        StonePieceSpecsHomes.stoneBench(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2)
    );

    public static final BLibHolder<WrightPieceBlock> STONE_NICHE = piece(
        WrightSet.HOMES,
        "SHELF NICHE",
        "WALL",
        Material.STONE,
        "Stone Shelf Niche",
        StonePieceSpecsHomes.stoneNiche(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1)
    );

    public static final BLibHolder<WrightPieceBlock> HEARTH_MANTEL = piece(
        WrightSet.HOMES,
        "HEARTH MANTEL",
        "WALL",
        Material.STONE,
        "Hearth Mantel",
        StonePieceSpecsHomes.hearthMantel(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 5),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1),
        new WrightCatalog.Cost(() -> Items.COAL, 1)
    );

    public static final BLibHolder<WrightPieceBlock> STONE_CHEST = piece(
        WrightSet.HOMES,
        "STONE CHEST",
        "1X1",
        Material.STONE,
        "Stone Storage Chest",
        StonePieceSpecsHomes.stoneChest(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 4),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1),
        new WrightCatalog.Cost(() -> Items.CHEST, 1)
    );

    public static final BLibHolder<WrightPieceBlock> GRINDING_BENCH = piece(
        WrightSet.HOMES,
        "GRINDING BENCH",
        "1X1",
        Material.STONE,
        "Grinding Bench",
        StonePieceSpecsHomes.grindingBench(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3)
    );

    public static final BLibHolder<WrightPieceBlock> WASH_BASIN = piece(
        WrightSet.HOMES,
        "WASH BASIN",
        "1X1",
        Material.STONE,
        "Stone Wash Basin",
        StonePieceSpecsHomes.washBasin(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 4)
    );

    public static final BLibHolder<WrightPieceBlock> WINDOW_GRILLE = piece(
        WrightSet.HOMES,
        "WINDOW GRILLE",
        "1X1",
        Material.STONE,
        "Carved Window Grille",
        StonePieceSpecsHomes.windowGrille(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1)
    );

    public static final BLibHolder<WrightPieceBlock> RELIEF_HUNT = piece(
        WrightSet.HOMES,
        "HUNT RELIEF",
        "WALL",
        Material.STONE,
        "Relief Panel (Hunt)",
        StonePieceSpecsHomes.reliefHunt(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2)
    );

    public static final BLibHolder<WrightPieceBlock> RELIEF_HARVEST = piece(
        WrightSet.HOMES,
        "HARVEST RELIEF",
        "WALL",
        Material.STONE,
        "Relief Panel (Harvest)",
        StonePieceSpecsHomes.reliefHarvest(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2)
    );

    public static final BLibHolder<WrightPieceBlock> RELIEF_SERPENT = piece(
        WrightSet.HOMES,
        "SERPENT RELIEF",
        "WALL",
        Material.STONE,
        "Relief Panel (Serpent)",
        StonePieceSpecsHomes.reliefSerpent(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2)
    );

    public static final BLibHolder<WrightPieceBlock> BEAD_CURTAIN = piece(
        WrightSet.HOMES,
        "BEAD CURTAIN",
        "1X2",
        Material.CLOTH,
        "Bead Curtain",
        StonePieceSpecsHomes.beadCurtain(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.BONE_MEAL, 4)
    );

    public static final BLibHolder<WrightPieceBlock> MARKET_COUNTER = piece(
        WrightSet.VILLAGE,
        "MARKET COUNTER",
        "2X1",
        Material.STONE,
        "Stone Market Counter",
        StonePieceSpecsVillage.marketCounter(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 4),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 3)
    );

    public static final BLibHolder<WrightPieceBlock> FOUNTAIN_SPOUT = piece(
        WrightSet.VILLAGE,
        "FOUNTAIN SPOUT",
        "WALL",
        Material.STONE,
        "Carved Fountain Spout",
        StonePieceSpecsVillage.fountainSpout(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.EMERALD, 1)
    );

    public static final BLibHolder<WrightPieceBlock> LAMP_POST = piece(
        WrightSet.VILLAGE,
        "LAMP POST",
        "1X2",
        Material.STONE,
        "Stone Lamp Post",
        StonePieceSpecsVillage.lampPost(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.COAL, 1)
    );

    public static final BLibHolder<WrightPieceBlock> PLAZA_SUNDIAL = piece(
        WrightSet.VILLAGE,
        "PLAZA SUNDIAL",
        "1X1",
        Material.STONE,
        "Plaza Sundial",
        StonePieceSpecsVillage.plazaSundial(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 2)
    );

    public static final BLibHolder<WrightPieceBlock> CALENDAR_STONE = piece(
        WrightSet.VILLAGE,
        "CALENDAR STONE",
        "2X2",
        Material.STONE,
        "Calendar Stone",
        StonePieceSpecsVillage.calendarStone(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 6),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> WATER_CHANNEL = piece(
        WrightSet.VILLAGE,
        "WATER CHANNEL",
        "1X1",
        Material.STONE,
        "Stone Water Channel",
        StonePieceSpecsVillage.waterChannel(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2)
    );

    public static final BLibHolder<WrightPieceBlock> GATE_GUARDIAN = piece(
        WrightSet.VILLAGE,
        "GATE GUARDIAN",
        "1X2",
        Material.STONE,
        "Gate Guardian",
        StonePieceSpecsVillage.gateGuardian(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 3)
    );

    public static final BLibHolder<WrightPieceBlock> STONE_BACKBENCH = piece(
        WrightSet.VILLAGE,
        "BACK BENCH",
        "1X1",
        Material.STONE,
        "Bench with Backrest",
        StonePieceSpecsVillage.stoneBackbench(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2)
    );

    public static final BLibHolder<WrightPieceBlock> STEPPED_PLANTER = piece(
        WrightSet.VILLAGE,
        "STEPPED PLANTER",
        "2X2",
        Material.STONE,
        "Stepped Planter",
        StonePieceSpecsVillage.steppedPlanter(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 6),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 4),
        new WrightCatalog.Cost(() -> Items.DIRT, 2)
    );

    public static final BLibHolder<WrightPieceBlock> ROAD_STELE = piece(
        WrightSet.VILLAGE,
        "ROAD STELE",
        "1X2",
        Material.STONE,
        "Road Marker Stele",
        StonePieceSpecsVillage.roadStele(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2)
    );

    public static final BLibHolder<WrightPieceBlock> GOLD_PLATTER = piece(
        WrightSet.ORNATE,
        "OFFERING PLATE",
        "1X1",
        Material.METAL,
        "Gold Offering Platter",
        StonePieceSpecsOrnate.goldPlatter(),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 2),
        new WrightCatalog.Cost(() -> Items.COCOA_BEANS, 1)
    );

    public static final BLibHolder<WrightPieceBlock> JEWELED_CHALICE = piece(
        WrightSet.ORNATE,
        "JEWELED CHALICE",
        "1X1",
        Material.METAL,
        "Jeweled Chalice",
        StonePieceSpecsOrnate.jeweledChalice(),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 2),
        new WrightCatalog.Cost(() -> Items.EMERALD, 1)
    );

    public static final BLibHolder<WrightPieceBlock> JADE_STATUETTE = piece(
        WrightSet.ORNATE,
        "JADE STATUETTE",
        "1X1",
        Material.METAL,
        "Jade Statuette",
        StonePieceSpecsOrnate.jadeStatuette(),
        new WrightCatalog.Cost(() -> Items.EMERALD, 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> SUN_MEDALLION = piece(
        WrightSet.ORNATE,
        "SUN MEDALLION",
        "WALL",
        Material.METAL,
        "Gold Sun Medallion",
        StonePieceSpecsOrnate.sunMedallion(),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 3)
    );

    public static final BLibHolder<WrightPieceBlock> LAPIS_BOX = piece(
        WrightSet.ORNATE,
        "LAPIS INLAID BOX",
        "1X1",
        Material.METAL,
        "Lapis Inlaid Box",
        StonePieceSpecsOrnate.lapisBox(),
        new WrightCatalog.Cost(() -> Items.LAPIS_LAZULI, 4),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> CRYSTAL_SKULL = piece(
        WrightSet.ORNATE,
        "CRYSTAL SKULL",
        "1X1",
        Material.METAL,
        "Crystal Skull",
        StonePieceSpecsOrnate.crystalSkull(),
        new WrightCatalog.Cost(() -> Items.OBSIDIAN, 1),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1),
        new WrightCatalog.Cost(() -> Items.QUARTZ, 4)
    );

    public static final BLibHolder<WrightPieceBlock> FEATHERED_HEADDRESS = piece(
        WrightSet.ORNATE,
        "HEADDRESS",
        "1X1",
        Material.METAL,
        "Feathered Headdress",
        StonePieceSpecsOrnate.featheredHeaddress(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 2),
        new WrightCatalog.Cost(() -> Items.FEATHER, 4)
    );

    public static final BLibHolder<WrightPieceBlock> CEREMONIAL_DAGGER = piece(
        WrightSet.ORNATE,
        "RITUAL DAGGER",
        "1X1",
        Material.METAL,
        "Ceremonial Dagger",
        StonePieceSpecsOrnate.ceremonialDagger(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1),
        new WrightCatalog.Cost(() -> Items.OBSIDIAN, 1)
    );

    public static final BLibHolder<WrightPieceBlock> TREASURE_PILE = piece(
        WrightSet.ORNATE,
        "TREASURE PILE",
        "1X1",
        Material.METAL,
        "Treasure Pile",
        StonePieceSpecsOrnate.treasurePile(),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 4),
        new WrightCatalog.Cost(() -> Items.EMERALD, 1),
        new WrightCatalog.Cost(() -> Items.LAPIS_LAZULI, 1)
    );

    public static final BLibHolder<WrightPieceBlock> THRONE_CUSHION = piece(
        WrightSet.ORNATE,
        "THRONE CUSHION",
        "1X1",
        Material.CLOTH,
        "Throne Cushion",
        StonePieceSpecsOrnate.throneCushion(),
        new WrightCatalog.Cost(() -> Items.RED_WOOL, 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1),
        new WrightCatalog.Cost(() -> Items.LAPIS_LAZULI, 1)
    );

    public static final BLibHolder<WrightPieceBlock> REED_MAT_BED = piece(
        WrightSet.HOMES,
        "REED MAT BED",
        "BED",
        Material.WOOD,
        "Reed Mat Bed",
        StonePieceSpecsHomes.reedMatBed(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.SUGAR_CANE, 4),
        new WrightCatalog.Cost(() -> Items.WHITE_WOOL, 2)
    );

    public static final BLibHolder<WrightPieceBlock> HAMMOCK = piece(
        WrightSet.HOMES,
        "HAMMOCK",
        "BED",
        Material.WOOD,
        "Hammock",
        StonePieceSpecsHomes.hammock(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.CYAN_WOOL, 3),
        new WrightCatalog.Cost(() -> Items.STRING, 4)
    );

    public static final BLibHolder<WrightPieceBlock> STOOL = piece(
        WrightSet.HOMES,
        "STOOL",
        "1X1",
        Material.WOOD,
        "Stool",
        StonePieceSpecsHomes.stool(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 1),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 1)
    );

    public static final BLibHolder<WrightPieceBlock> PLANK_BENCH = piece(
        WrightSet.HOMES,
        "BENCH",
        "2X1",
        Material.WOOD,
        "Bench",
        StonePieceSpecsHomes.plankBench(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 2)
    );

    public static final BLibHolder<WrightPieceBlock> FLOOR_CUSHIONS = piece(
        WrightSet.HOMES,
        "FLOOR CUSHIONS",
        "1X1",
        Material.CLOTH,
        "Floor Cushions",
        StonePieceSpecsHomes.floorCushions(),
        new WrightCatalog.Cost(() -> Items.RED_WOOL, 1),
        new WrightCatalog.Cost(() -> Items.CYAN_WOOL, 1),
        new WrightCatalog.Cost(() -> Items.YELLOW_WOOL, 1)
    );

    public static final BLibHolder<WrightPieceBlock> DINING_TABLE = piece(
        WrightSet.HOMES,
        "TABLE",
        "1X1",
        Material.WOOD,
        "Table",
        StonePieceSpecsHomes.diningTable(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 2),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 1)
    );

    public static final BLibHolder<WrightPieceBlock> FEAST_TABLE = piece(
        WrightSet.HOMES,
        "FEAST TABLE",
        "2X1",
        Material.WOOD,
        "Feast Table",
        StonePieceSpecsHomes.feastTable(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 4),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> CLAY_HEARTH = piece(
        WrightSet.HOMES,
        "CLAY HEARTH",
        "1X1",
        Material.STONE,
        "Clay Hearth",
        StonePieceSpecsHomes.clayHearth(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 4),
        new WrightCatalog.Cost(() -> Items.COAL, 1)
    );

    public static final BLibHolder<WrightPieceBlock> GRINDING_STONE = piece(
        WrightSet.HOMES,
        "GRINDING STONE",
        "1X1",
        Material.STONE,
        "Grinding Stone",
        StonePieceSpecsHomes.grindingStone(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1)
    );

    public static final BLibHolder<WrightPieceBlock> WATER_JAR = piece(
        WrightSet.HOMES,
        "WATER JAR",
        "1X1",
        Material.STONE,
        "Water Jar",
        StonePieceSpecsHomes.waterJar(),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 4),
        new WrightCatalog.Cost(() -> Items.CYAN_DYE, 1)
    );

    public static final BLibHolder<WrightPieceBlock> STORAGE_COFFER = piece(
        WrightSet.HOMES,
        "STORAGE COFFER",
        "1X1",
        Material.WOOD,
        "Storage Coffer",
        StonePieceSpecsHomes.storageCoffer(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 6),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1),
        new WrightCatalog.Cost(() -> Items.IRON_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> WOVEN_BASKET = piece(
        WrightSet.HOMES,
        "WOVEN BASKET",
        "1X1",
        Material.WOOD,
        "Woven Basket",
        StonePieceSpecsHomes.wovenBasket(),
        new WrightCatalog.Cost(() -> Items.SUGAR_CANE, 6),
        new WrightCatalog.Cost(() -> Items.LEATHER, 1)
    );

    public static final BLibHolder<WrightPieceBlock> WOVEN_RUG = piece(
        WrightSet.HOMES,
        "WOVEN RUG",
        "1X1",
        Material.CLOTH,
        "Woven Rug",
        StonePieceSpecsHomes.wovenRug(),
        new WrightCatalog.Cost(() -> Items.RED_WOOL, 2),
        new WrightCatalog.Cost(() -> Items.YELLOW_WOOL, 1)
    );

    public static final BLibHolder<WrightPieceBlock> REED_SCREEN = piece(
        WrightSet.HOMES,
        "REED SCREEN",
        "1X2",
        Material.WOOD,
        "Reed Screen",
        StonePieceSpecsHomes.reedScreen(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.SUGAR_CANE, 6)
    );

    public static final BLibHolder<WrightPieceBlock> WALL_SCONCE = piece(
        WrightSet.LIGHTS,
        "WALL SCONCE",
        "WALL",
        Material.STONE,
        "Wall Sconce",
        StonePieceSpecsLights.wallSconce(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.COAL, 1)
    );

    public static final BLibHolder<WrightPieceBlock> STANDING_BRAZIER = piece(
        WrightSet.LIGHTS,
        "BRAZIER",
        "1X1",
        Material.STONE,
        "Standing Brazier",
        StonePieceSpecsLights.standingBrazier(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.IRON_INGOT, 3),
        new WrightCatalog.Cost(() -> Items.COAL, 1)
    );

    public static final BLibHolder<WrightPieceBlock> CLAY_LANTERN = piece(
        WrightSet.LIGHTS,
        "CLAY LANTERN",
        "1X1",
        Material.STONE,
        "Hanging Clay Lantern",
        StonePieceSpecsLights.clayLantern(),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 4),
        new WrightCatalog.Cost(() -> Items.STRING, 2),
        new WrightCatalog.Cost(() -> Items.COAL, 1)
    );

    public static final BLibHolder<WrightPieceBlock> FIRE_BOWL = piece(
        WrightSet.LIGHTS,
        "FIRE BOWL",
        "1X1",
        Material.STONE,
        "Fire Bowl",
        StonePieceSpecsLights.fireBowl(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.COAL, 2)
    );

    public static final BLibHolder<WrightPieceBlock> CANDLE_CLUSTER = piece(
        WrightSet.LIGHTS,
        "CANDLES",
        "1X1",
        Material.STONE,
        "Candle Cluster",
        StonePieceSpecsLights.candleCluster(),
        new WrightCatalog.Cost(() -> Items.CANDLE, 4),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 1)
    );

    public static final BLibHolder<WrightPieceBlock> TORCH_POST = piece(
        WrightSet.LIGHTS,
        "TORCH POST",
        "1X2",
        Material.WOOD,
        "Torch Post",
        StonePieceSpecsLights.torchPost(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 2),
        new WrightCatalog.Cost(() -> Items.COAL, 1)
    );

    public static final BLibHolder<WrightPieceBlock> SKULL_LAMP = piece(
        WrightSet.LIGHTS,
        "SKULL LAMP",
        "1X1",
        Material.STONE,
        "Skull Lamp",
        StonePieceSpecsLights.skullLamp(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.SKELETON_SKULL, 1),
        new WrightCatalog.Cost(() -> Items.CANDLE, 1),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> SACRIFICIAL_ALTAR = piece(
        WrightSet.TEMPLE,
        "SACRIFICE ALTAR",
        "2X1",
        Material.STONE,
        "Sacrificial Altar",
        StonePieceSpecsTemple.sacrificialAltar(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 4),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> CHOSENS_BIER = piece(
        WrightSet.TEMPLE,
        "CHOSEN'S BIER",
        "2X1",
        Material.STONE,
        "The Chosen's Bier",
        StonePieceSpecsTemple.chosensBier(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 4),
        new WrightCatalog.Cost(() -> Items.WHITE_WOOL, 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> OFFERING_ALTAR = piece(
        WrightSet.TEMPLE,
        "OFFERING ALTAR",
        "1X1",
        Material.STONE,
        "Offering Altar",
        StonePieceSpecsTemple.offeringAltar(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 2),
        new WrightCatalog.Cost(() -> Items.EMERALD, 1)
    );

    public static final BLibHolder<WrightPieceBlock> MEDALLION_SHRINE = piece(
        WrightSet.TEMPLE,
        "MEDAL SHRINE",
        "WALL",
        Material.STONE,
        "Holy Medallion Shrine",
        StonePieceSpecsTemple.medallionShrine(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 2)
    );

    public static final BLibHolder<WrightPieceBlock> SERPENT_PILLAR = piece(
        WrightSet.TEMPLE,
        "SERPENT PILLAR",
        "1X3",
        Material.STONE,
        "Feathered Serpent Pillar",
        StonePieceSpecsTemple.serpentPillar(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 4),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.EMERALD, 2),
        new WrightCatalog.Cost(() -> Items.FEATHER, 4)
    );

    public static final BLibHolder<WrightPieceBlock> GLYPH_STELE = piece(
        WrightSet.TEMPLE,
        "GLYPH STELE",
        "1X2",
        Material.STONE,
        "Glyph Stele",
        StonePieceSpecsTemple.glyphStele(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2)
    );

    public static final BLibHolder<WrightPieceBlock> OBELISK = piece(
        WrightSet.TEMPLE,
        "OBELISK",
        "1X3",
        Material.STONE,
        "Obelisk",
        StonePieceSpecsTemple.obelisk(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 5),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 2)
    );

    public static final BLibHolder<WrightPieceBlock> INCENSE_BURNER = piece(
        WrightSet.TEMPLE,
        "INCENSE BURNER",
        "1X1",
        Material.STONE,
        "Incense Burner",
        StonePieceSpecsTemple.incenseBurner(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 1),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 2),
        new WrightCatalog.Cost(() -> Items.COAL, 1)
    );

    public static final BLibHolder<WrightPieceBlock> PRAYER_MAT = piece(
        WrightSet.TEMPLE,
        "PRAYER MAT",
        "1X1",
        Material.CLOTH,
        "Prayer Mat",
        StonePieceSpecsTemple.prayerMat(),
        new WrightCatalog.Cost(() -> Items.RED_WOOL, 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> TEMPLE_BRAZIER = piece(
        WrightSet.TEMPLE,
        "TEMPLE BRAZIER",
        "1X2",
        Material.STONE,
        "Temple Brazier",
        StonePieceSpecsTemple.templeBrazier(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.COAL, 2)
    );

    public static final BLibHolder<WrightPieceBlock> SARCOPHAGUS = piece(
        WrightSet.TEMPLE,
        "SARCOPHAGUS",
        "1X2",
        Material.STONE,
        "Sarcophagus",
        StonePieceSpecsTemple.sarcophagus(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 6),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1),
        new WrightCatalog.Cost(() -> Items.CHEST, 1)
    );

    public static final BLibHolder<WrightPieceBlock> CANOPIC_JARS = piece(
        WrightSet.TEMPLE,
        "CANOPIC JARS",
        "1X1",
        Material.STONE,
        "Canopic Jars",
        StonePieceSpecsTemple.canopicJars(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 1),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 3),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1),
        new WrightCatalog.Cost(() -> Items.EMERALD, 1)
    );

    public static final BLibHolder<WrightPieceBlock> MARKET_STALL = piece(
        WrightSet.VILLAGE,
        "MARKET STALL",
        "2X2",
        Material.WOOD,
        "Market Stall",
        StonePieceSpecsVillage.marketStall(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 6),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.RED_WOOL, 2),
        new WrightCatalog.Cost(() -> Items.WHITE_WOOL, 2)
    );

    public static final BLibHolder<WrightPieceBlock> VILLAGE_WELL = piece(
        WrightSet.VILLAGE,
        "WELL",
        "2X2",
        Material.STONE,
        "Well",
        StonePieceSpecsVillage.villageWell(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 8),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 4),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 4),
        new WrightCatalog.Cost(() -> Items.STRING, 2)
    );

    public static final BLibHolder<WrightPieceBlock> VILLAGE_FOUNTAIN = piece(
        WrightSet.VILLAGE,
        "FOUNTAIN",
        "2X2",
        Material.STONE,
        "Fountain",
        StonePieceSpecsVillage.villageFountain(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 8),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 4),
        new WrightCatalog.Cost(() -> Items.EMERALD, 1)
    );

    public static final BLibHolder<WrightPieceBlock> WATER_TROUGH = piece(
        WrightSet.VILLAGE,
        "WATER TROUGH",
        "2X1",
        Material.WOOD,
        "Water Trough",
        StonePieceSpecsVillage.waterTrough(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 5),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 1)
    );

    public static final BLibHolder<WrightPieceBlock> BALLCOURT_RING = piece(
        WrightSet.VILLAGE,
        "BALL RING",
        "WALL",
        Material.STONE,
        "Ball-Court Ring",
        StonePieceSpecsVillage.ballcourtRing(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1)
    );

    public static final BLibHolder<WrightPieceBlock> BANNER_POLE = piece(
        WrightSet.VILLAGE,
        "BANNER POLE",
        "1X3",
        Material.WOOD,
        "Banner Pole",
        StonePieceSpecsVillage.bannerPole(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 3),
        new WrightCatalog.Cost(() -> Items.RED_WOOL, 3),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> STONE_PLANTER = piece(
        WrightSet.VILLAGE,
        "STONE PLANTER",
        "1X1",
        Material.STONE,
        "Stone Planter",
        StonePieceSpecsVillage.stonePlanter(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(() -> Items.DIRT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> FLOWER_URN = piece(
        WrightSet.VILLAGE,
        "FLOWER URN",
        "1X1",
        Material.STONE,
        "Flower Urn",
        StonePieceSpecsVillage.flowerUrn(),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 4),
        new WrightCatalog.Cost(() -> Items.RED_DYE, 1)
    );

    public static final BLibHolder<WrightPieceBlock> PARROT_PERCH = piece(
        WrightSet.VILLAGE,
        "PARROT PERCH",
        "1X2",
        Material.WOOD,
        "Parrot Perch",
        StonePieceSpecsVillage.parrotPerch(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.FEATHER, 2)
    );

    public static final BLibHolder<WrightPieceBlock> BIRD_CAGE = piece(
        WrightSet.VILLAGE,
        "BIRD CAGE",
        "1X1",
        Material.WOOD,
        "Bird Cage",
        StonePieceSpecsVillage.birdCage(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 1),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.SUGAR_CANE, 2)
    );

    public static final BLibHolder<WrightPieceBlock> BOUNDARY_MARKER = piece(
        WrightSet.VILLAGE,
        "BORDER MARKER",
        "1X2",
        Material.STONE,
        "Boundary Marker",
        StonePieceSpecsVillage.boundaryMarker(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.RED_DYE, 1)
    );

    public static final BLibHolder<WrightPieceBlock> FIREWOOD_STACK = piece(
        WrightSet.VILLAGE,
        "FIREWOOD",
        "1X1",
        Material.WOOD,
        "Firewood Stack",
        StonePieceSpecsVillage.firewoodStack(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 3)
    );

    public static final BLibHolder<WrightPieceBlock> POT_CLUSTER = piece(
        WrightSet.CLUTTER,
        "POT CLUSTER",
        "1X1",
        Material.STONE,
        "Pot Cluster",
        StonePieceSpecsClutter.potCluster(),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 3),
        new WrightCatalog.Cost(() -> Items.RED_DYE, 1)
    );

    public static final BLibHolder<WrightPieceBlock> GOURDS = piece(
        WrightSet.CLUTTER,
        "GOURDS",
        "1X1",
        Material.CLOTH,
        "Gourds",
        StonePieceSpecsClutter.gourds(),
        new WrightCatalog.Cost(() -> Items.PUMPKIN, 1)
    );

    public static final BLibHolder<WrightPieceBlock> CACAO_BOWL = piece(
        WrightSet.CLUTTER,
        "CACAO BOWL",
        "1X1",
        Material.STONE,
        "Cacao Bowl",
        StonePieceSpecsClutter.cacaoBowl(),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 1),
        new WrightCatalog.Cost(() -> Items.COCOA_BEANS, 3)
    );

    public static final BLibHolder<WrightPieceBlock> FRUIT_BASKET = piece(
        WrightSet.CLUTTER,
        "FRUIT BASKET",
        "1X1",
        Material.WOOD,
        "Fruit Basket",
        StonePieceSpecsClutter.fruitBasket(),
        new WrightCatalog.Cost(() -> Items.SUGAR_CANE, 2),
        new WrightCatalog.Cost(() -> Items.APPLE, 2)
    );

    public static final BLibHolder<WrightPieceBlock> CORN_BOWL = piece(
        WrightSet.CLUTTER,
        "CORN BOWL",
        "1X1",
        Material.STONE,
        "Corn Bowl",
        StonePieceSpecsClutter.cornBowl(),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 1),
        new WrightCatalog.Cost(() -> Items.WHEAT, 2)
    );

    public static final BLibHolder<WrightPieceBlock> STACKED_PLATES = piece(
        WrightSet.CLUTTER,
        "STACKED PLATES",
        "1X1",
        Material.STONE,
        "Stacked Plates",
        StonePieceSpecsClutter.stackedPlates(),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 3),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> JEWELLERY_BOX = piece(
        WrightSet.CLUTTER,
        "JEWELLERY BOX",
        "1X1",
        Material.WOOD,
        "Jewellery Box",
        StonePieceSpecsClutter.jewelleryBox(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 1),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1),
        new WrightCatalog.Cost(() -> Items.EMERALD, 1)
    );

    public static final BLibHolder<WrightPieceBlock> GEM_DISH = piece(
        WrightSet.CLUTTER,
        "GEM DISH",
        "1X1",
        Material.METAL,
        "Gem Dish",
        StonePieceSpecsClutter.gemDish(),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1),
        new WrightCatalog.Cost(() -> Items.EMERALD, 1),
        new WrightCatalog.Cost(() -> Items.AMETHYST_SHARD, 1),
        new WrightCatalog.Cost(() -> Items.LAPIS_LAZULI, 1)
    );

    public static final BLibHolder<WrightPieceBlock> TRINKET_PILE = piece(
        WrightSet.CLUTTER,
        "GOLD TRINKETS",
        "1X1",
        Material.METAL,
        "Gold Trinket Pile",
        StonePieceSpecsClutter.trinketPile(),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 2),
        new WrightCatalog.Cost(() -> Items.EMERALD, 1)
    );

    public static final BLibHolder<WrightPieceBlock> SMALL_IDOLS = piece(
        WrightSet.CLUTTER,
        "SMALL IDOLS",
        "1X1",
        Material.STONE,
        "Small Idols",
        StonePieceSpecsClutter.smallIdols(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 1),
        new WrightCatalog.Cost(() -> Items.EMERALD, 1)
    );

    public static final BLibHolder<WrightPieceBlock> CLAY_CANDLES = piece(
        WrightSet.CLUTTER,
        "CLAY CANDLES",
        "1X1",
        Material.STONE,
        "Clay Candles",
        StonePieceSpecsClutter.clayCandles(),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 2),
        new WrightCatalog.Cost(() -> Items.CANDLE, 2)
    );

    public static final BLibHolder<WrightPieceBlock> FEATHER_BUNDLE = piece(
        WrightSet.CLUTTER,
        "FEATHERS",
        "1X1",
        Material.WOOD,
        "Feather Bundle",
        StonePieceSpecsClutter.featherBundle(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 1),
        new WrightCatalog.Cost(() -> Items.FEATHER, 4)
    );

    public static final BLibHolder<WrightPieceBlock> FOLDED_CODEX = piece(
        WrightSet.CLUTTER,
        "FOLDED CODEX",
        "1X1",
        Material.CLOTH,
        "Folded Codex",
        StonePieceSpecsClutter.foldedCodex(),
        new WrightCatalog.Cost(() -> Items.PAPER, 3),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> ROPE_COIL = piece(
        WrightSet.CLUTTER,
        "ROPE COIL",
        "1X1",
        Material.CLOTH,
        "Rope Coil",
        StonePieceSpecsClutter.ropeCoil(),
        new WrightCatalog.Cost(() -> Items.STRING, 6)
    );

    public static final BLibHolder<WrightPieceBlock> WOVEN_BAG = piece(
        WrightSet.CLUTTER,
        "WOVEN BAG",
        "1X1",
        Material.CLOTH,
        "Woven Bag",
        StonePieceSpecsClutter.wovenBag(),
        new WrightCatalog.Cost(() -> Items.SUGAR_CANE, 3),
        new WrightCatalog.Cost(() -> Items.RED_DYE, 1)
    );

    public static final BLibHolder<WrightPieceBlock> HAND_DRUM = piece(
        WrightSet.CLUTTER,
        "HAND DRUM",
        "1X1",
        Material.WOOD,
        "Hand Drum",
        StonePieceSpecsClutter.handDrum(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 1),
        new WrightCatalog.Cost(() -> Items.LEATHER, 1)
    );

    public static final BLibHolder<WrightPieceBlock> BONE_FLUTE = piece(
        WrightSet.CLUTTER,
        "BONE FLUTE",
        "1X1",
        Material.STONE,
        "Bone Flute",
        StonePieceSpecsClutter.boneFlute(),
        new WrightCatalog.Cost(() -> Items.BONE, 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> CARVING_HORSE = piece(
        WrightSet.WORKSHOP,
        "CARVING HORSE",
        "1X1",
        Material.WOOD,
        "Carving Horse",
        StonePieceSpecsWorkshop.carvingHorse(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 1),
        new WrightCatalog.Cost(() -> Items.IRON_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> DYE_VATS = piece(
        WrightSet.WORKSHOP,
        "DYE VATS",
        "1X1",
        Material.WOOD,
        "Dye Vats",
        StonePieceSpecsWorkshop.dyeVats(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 3),
        new WrightCatalog.Cost(() -> Items.RED_DYE, 1),
        new WrightCatalog.Cost(() -> Items.CYAN_DYE, 1),
        new WrightCatalog.Cost(() -> Items.YELLOW_DYE, 1)
    );

    public static final BLibHolder<WrightPieceBlock> DRYING_LINE = piece(
        WrightSet.WORKSHOP,
        "DRYING LINE",
        "1X2",
        Material.WOOD,
        "Cloth Drying Line",
        StonePieceSpecsWorkshop.dryingLine(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.STRING, 2),
        new WrightCatalog.Cost(() -> Items.WHITE_WOOL, 3)
    );

    public static final BLibHolder<WrightPieceBlock> CUTTING_BLOCK = piece(
        WrightSet.WORKSHOP,
        "CUTTING BLOCK",
        "1X1",
        Material.STONE,
        "Stone Cutting Block",
        StonePieceSpecsWorkshop.cuttingBlock(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(() -> Items.IRON_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> GLYPH_TEMPLATE = piece(
        WrightSet.WORKSHOP,
        "GLYPH BOARD",
        "1X2",
        Material.WOOD,
        "Glyph Template Board",
        StonePieceSpecsWorkshop.glyphTemplate(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 2),
        new WrightCatalog.Cost(() -> Items.BONE_MEAL, 1)
    );

    public static final BLibHolder<WrightPieceBlock> CARVED_PILE = piece(
        WrightSet.WORKSHOP,
        "CARVED PILE",
        "1X1",
        Material.STONE,
        "Carved Block Pile",
        StonePieceSpecsWorkshop.carvedPile(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2)
    );

    public static final BLibHolder<WrightPieceBlock> STONE_FORGE = piece(
        WrightSet.WORKSHOP,
        "STONE FORGE",
        "1X2",
        Material.STONE,
        "Stone Forge",
        StonePieceSpecsWorkshop.stoneForge(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 4),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(() -> Items.COAL, 2)
    );

    public static final BLibHolder<WrightPieceBlock> BELLOWS = piece(
        WrightSet.WORKSHOP,
        "BELLOWS",
        "1X1",
        Material.WOOD,
        "Bellows",
        StonePieceSpecsWorkshop.bellows(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 2),
        new WrightCatalog.Cost(() -> Items.LEATHER, 2),
        new WrightCatalog.Cost(() -> Items.IRON_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> QUENCH_TROUGH = piece(
        WrightSet.WORKSHOP,
        "QUENCH TROUGH",
        "1X1",
        Material.STONE,
        "Quench Trough",
        StonePieceSpecsWorkshop.quenchTrough(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(() -> Items.IRON_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> TANNING_FRAME = piece(
        WrightSet.WORKSHOP,
        "TANNING FRAME",
        "1X2",
        Material.WOOD,
        "Tanning Frame",
        StonePieceSpecsWorkshop.tanningFrame(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 3),
        new WrightCatalog.Cost(() -> Items.LEATHER, 2)
    );

    public static final BLibHolder<WrightPieceBlock> MASK_BENCH = piece(
        WrightSet.WORKSHOP,
        "MASK BENCH",
        "1X1",
        Material.WOOD,
        "Mask Carving Bench",
        StonePieceSpecsWorkshop.maskBench(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 3),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.IRON_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> ARMOUR_DUMMY = piece(
        WrightSet.WORKSHOP,
        "ARMOUR DUMMY",
        "1X2",
        Material.WOOD,
        "Armour Dummy",
        StonePieceSpecsWorkshop.armourDummy(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 1),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.LEATHER, 4),
        new WrightCatalog.Cost(() -> Items.IRON_NUGGET, 4)
    );

    public static final BLibHolder<WrightPieceBlock> BUTCHER_BLOCK = piece(
        WrightSet.WORKSHOP,
        "BUTCHER BLOCK",
        "1X1",
        Material.WOOD,
        "Butcher Block",
        StonePieceSpecsWorkshop.butcherBlock(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.IRON_INGOT, 1),
        new WrightCatalog.Cost(() -> Items.BEEF, 1)
    );

    public static final BLibHolder<WrightPieceBlock> MEAT_RACK = piece(
        WrightSet.WORKSHOP,
        "MEAT RACK",
        "1X2",
        Material.WOOD,
        "Meat Drying Rack",
        StonePieceSpecsWorkshop.meatRack(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 3),
        new WrightCatalog.Cost(() -> Items.BEEF, 2)
    );

    public static final BLibHolder<WrightPieceBlock> HERB_RACK = piece(
        WrightSet.WORKSHOP,
        "HERB RACK",
        "1X2",
        Material.WOOD,
        "Herb Drying Rack",
        StonePieceSpecsWorkshop.herbRack(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 3),
        new WrightCatalog.Cost(() -> Items.WHEAT, 2)
    );

    public static final BLibHolder<WrightPieceBlock> FRUIT_CRATES = piece(
        WrightSet.WORKSHOP,
        "FRUIT CRATES",
        "1X1",
        Material.WOOD,
        "Fruit Crates",
        StonePieceSpecsWorkshop.fruitCrates(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 4),
        new WrightCatalog.Cost(() -> Items.APPLE, 2)
    );

    // Nov 11 - a member's large fruit crate: one big banded crate of oranges.
    public static final BLibHolder<WrightPieceBlock> LARGE_FRUIT_CRATE = piece(
        WrightSet.WORKSHOP,
        "LARGE CRATE",
        "1X1",
        Material.WOOD,
        "Large Fruit Crate",
        StonePieceSpecsWorkshop.largeFruitCrate(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 6),
        new WrightCatalog.Cost(() -> Items.IRON_NUGGET, 3),
        new WrightCatalog.Cost(() -> Items.APPLE, 2)
    );

    public static final BLibHolder<WrightPieceBlock> GATHERING_BASKETS = piece(
        WrightSet.WORKSHOP,
        "BASKETS",
        "1X1",
        Material.WOOD,
        "Gathering Baskets",
        StonePieceSpecsWorkshop.gatheringBaskets(),
        new WrightCatalog.Cost(() -> Items.SUGAR_CANE, 6)
    );

    public static final BLibHolder<WrightPieceBlock> HERB_TABLE = piece(
        WrightSet.WORKSHOP,
        "HERB TABLE",
        "1X1",
        Material.WOOD,
        "Herb Table",
        StonePieceSpecsWorkshop.herbTable(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 3),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 2),
        new WrightCatalog.Cost(() -> Items.WHEAT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> RITUAL_DRUM = piece(
        WrightSet.WORKSHOP,
        "RITUAL DRUM",
        "1X1",
        Material.WOOD,
        "Ritual Drum",
        StonePieceSpecsWorkshop.ritualDrum(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.LEATHER, 1),
        new WrightCatalog.Cost(() -> Items.RED_DYE, 1)
    );

    public static final BLibHolder<WrightPieceBlock> TRAINING_DUMMY = piece(
        WrightSet.WORKSHOP,
        "TRAINING DUMMY",
        "1X2",
        Material.WOOD,
        "Training Dummy",
        StonePieceSpecsWorkshop.trainingDummy(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.HAY_BLOCK, 1)
    );

    public static final BLibHolder<WrightPieceBlock> WAR_DRUM = piece(
        WrightSet.WORKSHOP,
        "WAR DRUM",
        "1X1",
        Material.WOOD,
        "War Drum",
        StonePieceSpecsWorkshop.warDrum(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 3),
        new WrightCatalog.Cost(() -> Items.LEATHER, 2),
        new WrightCatalog.Cost(() -> Items.RED_DYE, 1)
    );

    public static final BLibHolder<WrightPieceBlock> PURIFICATION_BASIN = piece(
        WrightSet.WORKSHOP,
        "PURIFY BASIN",
        "1X1",
        Material.STONE,
        "Purification Basin",
        StonePieceSpecsWorkshop.purificationBasin(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 4),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> MEDALLION_DAIS = piece(
        WrightSet.WORKSHOP,
        "MEDAL DAIS",
        "1X1",
        Material.STONE,
        "Medallion Dais",
        StonePieceSpecsWorkshop.medallionDais(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 2)
    );

    public static final BLibHolder<WrightPieceBlock> SPIRIT_TOTEM = piece(
        WrightSet.SHAMAN,
        "SPIRIT TOTEM",
        "1X3",
        Material.WOOD,
        "Spirit Totem",
        StonePieceSpecsShaman.spiritTotem(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 3),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.FEATHER, 3)
    );

    public static final BLibHolder<WrightPieceBlock> BONE_ALTAR = piece(
        WrightSet.SHAMAN,
        "BONE ALTAR",
        "1X1",
        Material.STONE,
        "Bone Altar",
        StonePieceSpecsShaman.boneAltar(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 4),
        new WrightCatalog.Cost(() -> Items.BONE, 4),
        new WrightCatalog.Cost(() -> Items.SKELETON_SKULL, 1),
        new WrightCatalog.Cost(() -> Items.CANDLE, 3)
    );

    public static final BLibHolder<WrightPieceBlock> SMOKE_BOWL = piece(
        WrightSet.SHAMAN,
        "SMOKE BOWL",
        "1X1",
        Material.WOOD,
        "Smoke Bowl",
        StonePieceSpecsShaman.smokeBowl(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 2)
    );

    public static final BLibHolder<WrightPieceBlock> POTION_SHELF = piece(
        WrightSet.SHAMAN,
        "POTION SHELF",
        "WALL",
        Material.WOOD,
        "Potion Shelf",
        StonePieceSpecsShaman.potionShelf(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 2),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 2),
        new WrightCatalog.Cost(() -> Items.PUMPKIN, 1)
    );

    public static final BLibHolder<WrightPieceBlock> HANGING_CHARMS = piece(
        WrightSet.SHAMAN,
        "CHARMS",
        "1X1",
        Material.WOOD,
        "Hanging Charms",
        StonePieceSpecsShaman.hangingCharms(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 1),
        new WrightCatalog.Cost(() -> Items.BONE, 2),
        new WrightCatalog.Cost(() -> Items.STRING, 2),
        new WrightCatalog.Cost(() -> Items.FEATHER, 2)
    );

    public static final BLibHolder<WrightPieceBlock> SHAMAN_MAT = piece(
        WrightSet.SHAMAN,
        "SHAMAN'S MAT",
        "1X1",
        Material.CLOTH,
        "Shaman's Mat",
        StonePieceSpecsShaman.shamanMat(),
        new WrightCatalog.Cost(() -> Items.RED_WOOL, 2),
        new WrightCatalog.Cost(() -> Items.CYAN_WOOL, 1)
    );

    public static final BLibHolder<WrightPieceBlock> READING_BONES = piece(
        WrightSet.SHAMAN,
        "READING BONES",
        "1X1",
        Material.WOOD,
        "Reading Bones",
        StonePieceSpecsShaman.readingBones(),
        new WrightCatalog.Cost(() -> Items.LEATHER, 1),
        new WrightCatalog.Cost(() -> Items.BONE, 2)
    );

    public static final BLibHolder<WrightPieceBlock> MEDICINE_RACK = piece(
        WrightSet.SHAMAN,
        "MEDICINE RACK",
        "WALL",
        Material.WOOD,
        "Medicine Jar Rack",
        StonePieceSpecsShaman.medicineRack(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 1),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 2),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 3)
    );

    public static final BLibHolder<WrightPieceBlock> MEAT_HOOKS = piece(
        WrightSet.BUTCHER,
        "MEAT HOOKS",
        "WALL",
        Material.METAL,
        "Hanging Meat Hooks",
        StonePieceSpecsButcher.meatHooks(),
        new WrightCatalog.Cost(() -> Items.IRON_INGOT, 2),
        new WrightCatalog.Cost(() -> Items.BEEF, 2)
    );

    public static final BLibHolder<WrightPieceBlock> SMOKING_PIT = piece(
        WrightSet.BUTCHER,
        "SMOKING PIT",
        "2X1",
        Material.STONE,
        "Smoking Pit",
        StonePieceSpecsButcher.smokingPit(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 5),
        new WrightCatalog.Cost(() -> Items.IRON_INGOT, 2),
        new WrightCatalog.Cost(() -> Items.COAL, 2)
    );

    public static final BLibHolder<WrightPieceBlock> SALT_BARREL = piece(
        WrightSet.BUTCHER,
        "SALT BARREL",
        "1X1",
        Material.WOOD,
        "Salt Barrel",
        StonePieceSpecsButcher.saltBarrel(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 3),
        new WrightCatalog.Cost(() -> Items.IRON_INGOT, 1)
    );

    public static final BLibHolder<WrightPieceBlock> CLEAVER_RACK = piece(
        WrightSet.BUTCHER,
        "CLEAVER RACK",
        "WALL",
        Material.WOOD,
        "Cleaver Rack",
        StonePieceSpecsButcher.cleaverRack(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 1),
        new WrightCatalog.Cost(() -> Items.IRON_INGOT, 2)
    );

    public static final BLibHolder<WrightPieceBlock> BONE_PILE = piece(
        WrightSet.BUTCHER,
        "BONE PILE",
        "1X1",
        Material.STONE,
        "Bone Pile",
        StonePieceSpecsButcher.bonePile(),
        new WrightCatalog.Cost(() -> Items.BONE, 6)
    );

    public static final BLibHolder<WrightPieceBlock> HIDE_BUNDLE = piece(
        WrightSet.BUTCHER,
        "HIDE BUNDLE",
        "1X1",
        Material.CLOTH,
        "Hide Bundle",
        StonePieceSpecsButcher.hideBundle(),
        new WrightCatalog.Cost(() -> Items.LEATHER, 3),
        new WrightCatalog.Cost(() -> Items.STRING, 1)
    );

    public static final BLibHolder<WrightPieceBlock> GUT_BUCKET = piece(
        WrightSet.BUTCHER,
        "GUT BUCKET",
        "1X1",
        Material.STONE,
        "Gut Bucket",
        StonePieceSpecsButcher.gutBucket(),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 3)
    );

    public static final BLibHolder<WrightPieceBlock> SEED_JARS = piece(
        WrightSet.GATHERER,
        "SEED JARS",
        "1X1",
        Material.STONE,
        "Seed Jars",
        StonePieceSpecsGatherer.seedJars(),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 3),
        new WrightCatalog.Cost(() -> Items.WHEAT_SEEDS, 2)
    );

    public static final BLibHolder<WrightPieceBlock> ROOT_BIN = piece(
        WrightSet.GATHERER,
        "ROOT BIN",
        "1X1",
        Material.WOOD,
        "Root Bin",
        StonePieceSpecsGatherer.rootBin(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 3),
        new WrightCatalog.Cost(() -> Items.POTATO, 2)
    );

    public static final BLibHolder<WrightPieceBlock> CACAO_PILE = piece(
        WrightSet.GATHERER,
        "CACAO PILE",
        "1X1",
        Material.WOOD,
        "Cacao Pod Pile",
        StonePieceSpecsGatherer.cacaoPile(),
        new WrightCatalog.Cost(() -> Items.COCOA_BEANS, 6)
    );

    public static final BLibHolder<WrightPieceBlock> HONEY_POTS = piece(
        WrightSet.GATHERER,
        "HONEY POTS",
        "1X1",
        Material.STONE,
        "Honey Pots",
        StonePieceSpecsGatherer.honeyPots(),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 2),
        new WrightCatalog.Cost(() -> Items.HONEYCOMB, 1)
    );

    public static final BLibHolder<WrightPieceBlock> MUSHROOM_TRAY = piece(
        WrightSet.GATHERER,
        "MUSHROOM TRAY",
        "1X1",
        Material.WOOD,
        "Mushroom Tray",
        StonePieceSpecsGatherer.mushroomTray(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 1),
        new WrightCatalog.Cost(() -> Items.RED_MUSHROOM, 1),
        new WrightCatalog.Cost(() -> Items.BROWN_MUSHROOM, 1)
    );

    public static final BLibHolder<WrightPieceBlock> FLOWER_BUNDLE = piece(
        WrightSet.GATHERER,
        "FLOWER BUNDLE",
        "1X1",
        Material.CLOTH,
        "Flower Bundle",
        StonePieceSpecsGatherer.flowerBundle(),
        new WrightCatalog.Cost(() -> Items.POPPY, 3),
        new WrightCatalog.Cost(() -> Items.STRING, 1)
    );

    public static final BLibHolder<WrightPieceBlock> CARRYING_FRAME = piece(
        WrightSet.GATHERER,
        "CARRY FRAME",
        "1X2",
        Material.WOOD,
        "Woven Carrying Frame",
        StonePieceSpecsGatherer.carryingFrame(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.SUGAR_CANE, 4)
    );

    public static final BLibHolder<WrightPieceBlock> TRACKER_TABLE = piece(
        WrightSet.TRACKER,
        "TRACKER TABLE",
        "1X1",
        Material.STONE,
        "Tracker Table",
        StonePieceSpecsTracker.trackerTable(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 2),
        new WrightCatalog.Cost(() -> Items.LEATHER, 1),
        new WrightCatalog.Cost(() -> Items.COMPASS, 1)
    );

    public static final BLibHolder<WrightPieceBlock> MAP_HIDE = piece(
        WrightSet.TRACKER,
        "MAP HIDE",
        "WALL",
        Material.WOOD,
        "Map Hide Wall",
        StonePieceSpecsTracker.mapHide(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.LEATHER, 2),
        new WrightCatalog.Cost(() -> Items.BLACK_DYE, 1)
    );

    public static final BLibHolder<WrightPieceBlock> TRAIL_MARKER = piece(
        WrightSet.TRACKER,
        "TRAIL MARKER",
        "1X1",
        Material.STONE,
        "Trail Marker",
        StonePieceSpecsTracker.trailMarker(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3)
    );

    public static final BLibHolder<WrightPieceBlock> WAYSTONE = piece(
        WrightSet.TRACKER,
        "WAYSTONE",
        "1X2",
        Material.STONE,
        "Waystone",
        StonePieceSpecsTracker.waystone(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2)
    );

    public static final BLibHolder<WrightPieceBlock> ROPE_BOARD = piece(
        WrightSet.TRACKER,
        "ROPE BOARD",
        "WALL",
        Material.WOOD,
        "Rope Map Board",
        StonePieceSpecsTracker.ropeBoard(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 2),
        new WrightCatalog.Cost(() -> Items.STRING, 3)
    );

    public static final BLibHolder<WrightPieceBlock> SPYGLASS_STAND = piece(
        WrightSet.TRACKER,
        "SPYGLASS",
        "1X1",
        Material.WOOD,
        "Spyglass Stand",
        StonePieceSpecsTracker.spyglassStand(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.GOLD_INGOT, 1),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.GLASS, 1)
    );

    public static final BLibHolder<WrightPieceBlock> FOOTPRINT_CASTS = piece(
        WrightSet.TRACKER,
        "FOOTPRINT CASTS",
        "1X1",
        Material.STONE,
        "Footprint Casts",
        StonePieceSpecsTracker.footprintCasts(),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 3)
    );

    public static final BLibHolder<WrightPieceBlock> SCOUT_PACK = piece(
        WrightSet.TRACKER,
        "SCOUT'S PACK",
        "1X2",
        Material.CLOTH,
        "Scout's Pack",
        StonePieceSpecsTracker.scoutPack(),
        new WrightCatalog.Cost(() -> Items.LEATHER, 3),
        new WrightCatalog.Cost(() -> Items.WHITE_WOOL, 1),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 1)
    );

    public static final BLibHolder<WrightPieceBlock> SIGNAL_HORN = piece(
        WrightSet.TRACKER,
        "SIGNAL HORN",
        "1X2",
        Material.WOOD,
        "Signal Horn",
        StonePieceSpecsTracker.signalHorn(),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.GOAT_HORN, 1)
    );

    public static final BLibHolder<WrightPieceBlock> WALL_SHELF = piece(
        WrightSet.SHELVES,
        "WALL SHELF",
        "WALL",
        Material.WOOD,
        "Wall Shelf",
        StonePieceSpecsShelves.wallShelf(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 2),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 1)
    );

    public static final BLibHolder<WrightPieceBlock> TALL_SHELF = piece(
        WrightSet.SHELVES,
        "TALL SHELF",
        "1X2",
        Material.WOOD,
        "Tall Shelf",
        StonePieceSpecsShelves.tallShelf(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 4),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2)
    );

    public static final BLibHolder<WrightPieceBlock> NICHE_SHELF = piece(
        WrightSet.SHELVES,
        "NICHE SHELF",
        "WALL",
        Material.STONE,
        "Stone Niche Shelf",
        StonePieceSpecsShelves.nicheShelf(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 3),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1)
    );

    public static final BLibHolder<WrightPieceBlock> POTTERY_SHELF = piece(
        WrightSet.SHELVES,
        "POTTERY SHELF",
        "2X2",
        Material.WOOD,
        "Pottery Shelf",
        StonePieceSpecsShelves.potteryShelf(),
        new WrightCatalog.Cost(() -> Items.JUNGLE_PLANKS, 4),
        new WrightCatalog.Cost(() -> Items.JUNGLE_LOG, 2),
        new WrightCatalog.Cost(() -> Items.CLAY_BALL, 4)
    );

    public static final BLibHolder<WrightPieceBlock> DISPLAY_PLINTH = piece(
        WrightSet.SHELVES,
        "DISPLAY PLINTH",
        "1X1",
        Material.STONE,
        "Display Plinth",
        StonePieceSpecsShelves.displayPlinth(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 2)
    );

    public static final BLibHolder<WrightPieceBlock> TROPHY_SHELF = piece(
        WrightSet.SHELVES,
        "TROPHY SHELF",
        "WALL",
        Material.STONE,
        "Trophy Shelf",
        StonePieceSpecsShelves.trophyShelf(),
        new WrightCatalog.Cost(PredatorBlocks.GREY_VILLAGE_POLISHED.base(), 2),
        new WrightCatalog.Cost(PredatorBlocks.RED_VILLAGE_POLISHED.base(), 1)
    );

    private StonePieces() {}

    /**
     * {@return the piece block registered as {@code id}} - for the workstations' menus, which check the block is there.
     */
    public static net.minecraft.world.level.block.Block byId(String id) {
        for (var holder : ALL) {
            if (holder.getPath().equals(id)) {
                return holder.get();
            }
        }

        throw new IllegalArgumentException("No Wright piece " + id);
    }

    private static BLibHolder<WrightPieceBlock> piece(
        WrightSet set,
        String label,
        String footprint,
        Material material,
        String name,
        WrightPieceSpec spec,
        WrightCatalog.Cost... costs
    ) {
        BLibHolder<WrightPieceBlock> holder = PredatorBlocks.REGISTRY.createHolder(
            spec.id(),
            // Only storage pieces carry a block entity (see WrightStoragePieceBlock).
            // Nov 9 fix - the special pieces first. The sarcophagus has storage (27 slots), so behind the storage
            // branch
            // it was built as a plain storage piece and SarcophagusBlock never ran. Nov 10 - the sarcophagus is storage
            // with a sliding lid (SarcophagusBlock keeps the storage); the sacrificial altar binds victims and places
            // in eight directions.
            // Nov 29 - the offering altar holds an offered skull until the next day.
            () -> spec.id().equals("offering_altar")
                ? new OfferingAltarBlock(properties(material, spec), spec)
                : spec.id().equals("sarcophagus")
                    ? new SarcophagusBlock(properties(material, spec), spec)
                    : spec.id().equals("sacrificial_altar")
                        ? new SacrificialAltarBlock(properties(material, spec), spec)
                        : spec.slots().length > 0
                            ? new WrightShelfPieceBlock(properties(material, spec), spec)
                            : spec.storage() > 0
                                ? new WrightStoragePieceBlock(properties(material, spec), spec)
                                // Nov 8 - the pieces marked dyeable take a colour; the hearths cook.
                                : DyeablePieces.IDS.contains(spec.id())
                                    ? new DyeablePieceBlock(properties(material, spec), spec)
                                    : spec.id().equals("clay_hearth")
                                        ? new HearthPieceBlock(properties(material, spec), spec, 4)
                                        : spec.id().equals("hearth_mantel")
                                            ? new HearthPieceBlock(properties(material, spec), spec, 2)
                                            : new WrightPieceBlock(properties(material, spec), spec)
        );
        ALL_LIST.add(holder);
        (material == Material.CLOTH ? CLOTH_LIST : material == Material.WOOD ? AXE_LIST : PICKAXE_LIST).add(holder);

        if (spec.storage() > 0) {
            STORAGE_LIST.add(holder);
        }

        if (spec.bed()) {
            BED_LIST.add(holder);
        }

        if (spec.slots().length > 0) {
            SHELF_LIST.add(holder);
        }

        CATALOG_LIST.add(new Entry(spec.id(), holder, set, label, footprint, costs));
        NAMES.put(spec.id(), name);
        return holder;
    }

    // Each call returns a fresh Properties: they are mutable and must never be shared between blocks.
    private static BlockBehaviour.Properties properties(Material material, WrightPieceSpec spec) {
        var properties = switch (material) {
            case STONE -> BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS).strength(2.0F, 6.0F).requiresCorrectToolForDrops();
            case METAL -> BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS)
                .strength(1.5F, 6.0F)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops();
            case WOOD -> BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_PLANKS).strength(1.5F, 3.0F);
            case CLOTH -> BlockBehaviour.Properties.ofFullCopy(Blocks.RED_WOOL).strength(0.5F);
        };

        if (spec.light() > 0) {
            properties.lightLevel(
                state -> spec.lights(WrightPieceBlock.partX(state), WrightPieceBlock.partY(state), WrightPieceBlock.partZ(state))
                    ? spec.light()
                    : 0
            );
        }

        // Pistons never split a multi-block piece.
        return properties.pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
            .noOcclusion()
            .isRedstoneConductor((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos) -> false);
    }

    public static void bootstrap() {}
}
