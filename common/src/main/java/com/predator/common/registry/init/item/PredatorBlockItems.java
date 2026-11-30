package com.predator.common.registry.init.item;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.predator.Predator;
import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.function.Supplier;

public class PredatorBlockItems {

    private static final BLibRegistry<Item> REGISTRY = Predator.MOD.registries().create(BuiltInRegistries.ITEM);

    public static final BLibHolder<BlockItem> TRIP_MINE_BLOCK = create("trip_mine", PredatorBlocks.TRIP_MINE_BLOCK);

    /** Nov 29 - the Veritanium Block. Fire resistant like every other veritanium item. */
    public static final BLibHolder<BlockItem> VERITANIUM_BLOCK = create(
        "veritanium_block",
        PredatorBlocks.VERITANIUM_BLOCK,
        new Item.Properties().fireResistant()
    );

    /** Oct 11 - one block item per village block, each named exactly as its block. */
    public static final java.util.List<BLibHolder<BlockItem>> VILLAGE_BLOCK_ITEMS = PredatorBlocks.VILLAGE_BLOCKS.stream()
        .map(block -> create(block.getPath(), block))
        .toList();

    /** Nov 7 - the Wright Table, and one block item per piece of furniture it makes (named as its block). */
    public static final BLibHolder<BlockItem> WRIGHT_TABLE = create(
        "wright_table",
        com.predator.common.gameplay.wright.WrightBlocks.WRIGHT_TABLE
    );

    public static final java.util.List<BLibHolder<BlockItem>> WRIGHT_DECOR_ITEMS = com.predator.common.gameplay.wright.WrightBlocks.DECOR
        .stream()
        .map(block -> create(block.getPath(), block))
        .toList();

    /** Nov 7 - the Honour set's display pieces, each named as its block. */
    public static final java.util.List<BLibHolder<BlockItem>> DISPLAY_ITEMS = com.predator.common.gameplay.wright.display.DisplayBlocks.ALL
        .stream()
        .map(block -> create(block.getPath(), block))
        .toList();

    /** Nov 8 - the stone and ornate pieces (Temple, Homes, Village, Ornate), each named as its block. */
    public static final java.util.List<BLibHolder<BlockItem>> STONE_PIECE_ITEMS = com.predator.common.gameplay.wright.piece.StonePieces.ALL
        .stream()
        .map(block -> create(block.getPath(), block))
        .toList();

    /**
     * Nov 8 - ⚠ CRASH FIX: the Mason, Metalsmith and Armorer workstations had blocks but no block items, and the
     * creative tab adds all three - vanilla throws "Stack size must be exactly 1" on an empty stack, so opening the
     * creative inventory crashed. They also could not be held, placed from the inventory or dropped when mined.
     */
    public static final BLibHolder<BlockItem> MASON_TABLE = create(
        "mason_table",
        com.predator.common.gameplay.wright.WrightBlocks.MASON_TABLE
    );

    public static final BLibHolder<BlockItem> METALSMITH_TABLE = create(
        "metalsmith_table",
        com.predator.common.gameplay.wright.WrightBlocks.METALSMITH_TABLE
    );

    public static final BLibHolder<BlockItem> ARMORER_TABLE = create(
        "armorer_table",
        com.predator.common.gameplay.wright.WrightBlocks.ARMORER_TABLE
    );

    /** Nov 8 - the Butcher's Hunter's Feast. One to a stack (each carries its own meats). */
    public static final BLibHolder<com.predator.common.gameplay.workstation.feast.FeastPlatterItem> HUNTERS_FEAST = REGISTRY.createHolder(
        "hunters_feast",
        () -> new com.predator.common.gameplay.workstation.feast.FeastPlatterItem(
            com.predator.common.gameplay.workstation.WorkstationBlocks.HUNTERS_FEAST.get(),
            new Item.Properties().stacksTo(1)
        )
    );

    /** Nov 8 - the Mason's statues, one item each (the weapon statues carry their replica as a component). */
    public static final java.util.List<BLibHolder<BlockItem>> STATUE_ITEMS = com.predator.common.gameplay.statue.StatueBlocks.ALL.stream()
        .map(
            block -> createBlockItem(
                block.getPath(),
                () -> new com.predator.common.gameplay.statue.StatueItem(block.get(), new Item.Properties().stacksTo(16))
            )
        )
        .toList();

    /** Nov 8 - the arena: its altar and boundary totems. */
    public static final BLibHolder<BlockItem> ARENA_ALTAR = create(
        "arena_altar",
        com.predator.common.gameplay.arena.ArenaBlocks.ARENA_ALTAR
    );

    /** Nov 10 - the ovomorph pedestal (shown by its own model in the inventory). */
    public static final BLibHolder<BlockItem> OVOMORPH_PEDESTAL = create(
        "ovomorph_pedestal",
        com.predator.common.gameplay.pedestal.PedestalBlocks.OVOMORPH_PEDESTAL
    );

    public static final BLibHolder<BlockItem> ARENA_TOTEM = create(
        "arena_totem",
        com.predator.common.gameplay.arena.ArenaBlocks.ARENA_TOTEM
    );

    /** Nov 7 - the Gatherer Station. */
    public static final BLibHolder<BlockItem> GATHERER_STATION = create(
        "gatherer_station",
        com.predator.common.gameplay.gatherer.GathererBlocks.GATHERER_STATION
    );

    /** Nov 7 - one item per caste, placing the floor or the wall skull. */
    public static final java.util.Map<com.predator.common.gameplay.wright.skull.XenoSkullCaste, BLibHolder<com.predator.common.gameplay.wright.skull.XenoSkullItem>> XENO_SKULL_ITEMS =
        xenoSkullItems();

    /** Nov 7 - small, medium and large skull stands. */
    public static final java.util.List<BLibHolder<BlockItem>> SKULL_STAND_ITEMS = java.util.Arrays.stream(
        com.predator.common.gameplay.wright.skull.TrophyStandSize.values()
    )
        .map(size -> create(size.id() + "_skull_stand", com.predator.common.gameplay.wright.skull.XenoSkulls.stand(size)))
        .toList();

    private static java.util.Map<com.predator.common.gameplay.wright.skull.XenoSkullCaste, BLibHolder<com.predator.common.gameplay.wright.skull.XenoSkullItem>> xenoSkullItems() {
        var map =
            new java.util.EnumMap<com.predator.common.gameplay.wright.skull.XenoSkullCaste, BLibHolder<com.predator.common.gameplay.wright.skull.XenoSkullItem>>(
                com.predator.common.gameplay.wright.skull.XenoSkullCaste.class
            );

        for (var caste : com.predator.common.gameplay.wright.skull.XenoSkullCaste.values()) {
            var floor = com.predator.common.gameplay.wright.skull.XenoSkulls.floor(caste);
            var wall = com.predator.common.gameplay.wright.skull.XenoSkulls.wall(caste);
            // Nov 29 - boss heads can be worn (TrophyHeadItem); boss trophies are rare.
            var rarity = caste.kind() == com.predator.common.gameplay.wright.skull.XenoSkullCaste.Kind.TROPHY
                ? net.minecraft.world.item.Rarity.RARE
                : net.minecraft.world.item.Rarity.UNCOMMON;
            map.put(
                caste,
                REGISTRY.<com.predator.common.gameplay.wright.skull.XenoSkullItem>createHolder(
                    caste.path(),
                    () -> caste.isHead()
                        ? new com.predator.common.gameplay.wright.skull.TrophyHeadItem(
                            caste,
                            floor.get(),
                            wall.get(),
                            new Item.Properties().rarity(rarity)
                        )
                        : new com.predator.common.gameplay.wright.skull.XenoSkullItem(
                            caste,
                            floor.get(),
                            wall.get(),
                            new Item.Properties().rarity(rarity)
                        )
                )
            );
        }

        return java.util.Collections.unmodifiableMap(map);
    }

    private static BLibHolder<BlockItem> create(String path, Supplier<? extends Block> blockSupplier) {
        return create(path, blockSupplier, new Item.Properties());
    }

    private static BLibHolder<BlockItem> create(String path, Supplier<? extends Block> blockSupplier, Item.Properties properties) {
        return createBlockItem(path, () -> new BlockItem(blockSupplier.get(), properties));
    }

    private static BLibHolder<BlockItem> createBlockItem(String path, Supplier<BlockItem> blockItemSupplier) {
        return REGISTRY.createHolder(path, blockItemSupplier);
    }

    public static void initialize() {
        REGISTRY.registerAll();
    }
}
