package com.predator.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.predator.Predator;
import com.predator.common.gameplay.block.entity.GauntletBlockEntity;
import com.predator.common.gameplay.block.entity.SkinnedCorpseBlockEntity;
import com.predator.common.gameplay.block.entity.TripMineBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

public class PredatorBlockEntityTypes {

    private static final BLibRegistry<BlockEntityType<?>> REGISTRY = Predator.MOD.registries().create(BuiltInRegistries.BLOCK_ENTITY_TYPE);

    public static final BLibHolder<BlockEntityType<TripMineBlockEntity>> TRIP_MINE = create(
        "trip_mine",
        () -> BlockEntityType.Builder.of(TripMineBlockEntity::new, PredatorBlocks.TRIP_MINE_BLOCK.get())
    );

    public static final BLibHolder<BlockEntityType<GauntletBlockEntity>> GAUNTLET = create(
        "gauntlet",
        () -> BlockEntityType.Builder.of(GauntletBlockEntity::new, PredatorBlocks.GAUNTLET_BLOCK.get())
    );

    public static final BLibHolder<BlockEntityType<SkinnedCorpseBlockEntity>> SKINNED_CORPSE = create(
        "skinned_corpse",
        () -> BlockEntityType.Builder.of(SkinnedCorpseBlockEntity::new, PredatorBlocks.SKINNED_CORPSE.get())
    );

    /** Nov 8 - the Arena Altar's centre: the border being chosen, or the arena it made. */
    public static final BLibHolder<BlockEntityType<com.predator.common.gameplay.arena.ArenaAltarBlockEntity>> ARENA_ALTAR = create(
        "arena_altar",
        () -> BlockEntityType.Builder.of(
            com.predator.common.gameplay.arena.ArenaAltarBlockEntity::new,
            com.predator.common.gameplay.arena.ArenaBlocks.ARENA_ALTAR.get()
        )
    );

    /** Nov 8 - the clay hearth and hearth mantel: what is roasting on them. */
    public static final BLibHolder<BlockEntityType<com.predator.common.gameplay.wright.piece.HearthBlockEntity>> HEARTH = create(
        "hearth",
        () -> BlockEntityType.Builder.of(
            com.predator.common.gameplay.wright.piece.HearthBlockEntity::new,
            com.predator.common.gameplay.wright.piece.StonePieces.CLAY_HEARTH.get(),
            com.predator.common.gameplay.wright.piece.StonePieces.HEARTH_MANTEL.get()
        )
    );

    /** Nov 29 - the Offering Altar: the skull resting on it until the next day. */
    public static final BLibHolder<BlockEntityType<com.predator.common.gameplay.wright.piece.OfferingAltarBlockEntity>> OFFERING_ALTAR =
        create(
            "offering_altar",
            () -> BlockEntityType.Builder.of(
                com.predator.common.gameplay.wright.piece.OfferingAltarBlockEntity::new,
                com.predator.common.gameplay.wright.piece.StonePieces.OFFERING_ALTAR.get()
            )
        );

    /** Nov 8 - a Mason statue's origin part (its replica); one type for all 40 statues. */
    public static final BLibHolder<BlockEntityType<com.predator.common.gameplay.statue.StatueBlockEntity>> STATUE = create(
        "statue",
        () -> BlockEntityType.Builder.of(
            com.predator.common.gameplay.statue.StatueBlockEntity::new,
            com.predator.common.gameplay.statue.StatueBlocks.ALL.stream()
                .map(holder -> (net.minecraft.world.level.block.Block) holder.get())
                .toArray(net.minecraft.world.level.block.Block[]::new)
        )
    );

    /** Nov 10 - the ovomorph pedestal's centre: the egg inside and how far it is open. */
    public static final BLibHolder<BlockEntityType<com.predator.common.gameplay.pedestal.OvomorphPedestalBlockEntity>> OVOMORPH_PEDESTAL =
        create(
            "ovomorph_pedestal",
            () -> BlockEntityType.Builder.of(
                com.predator.common.gameplay.pedestal.OvomorphPedestalBlockEntity::new,
                com.predator.common.gameplay.pedestal.PedestalBlocks.OVOMORPH_PEDESTAL.get()
            )
        );

    /** Nov 7 - the Wright Table's store, outputs and craft queue. */
    public static final BLibHolder<BlockEntityType<com.predator.common.gameplay.wright.WrightTableBlockEntity>> WRIGHT_TABLE = create(
        "wright_table",
        () -> BlockEntityType.Builder.of(
            com.predator.common.gameplay.wright.WrightTableBlockEntity::new,
            com.predator.common.gameplay.wright.WrightBlocks.WRIGHT_TABLE.get(),
            // Nov 8 - the Armorer and Mason Tables are catalog tables too; the catalog follows the block (CatalogKind).
            com.predator.common.gameplay.wright.WrightBlocks.ARMORER_TABLE.get(),
            com.predator.common.gameplay.wright.WrightBlocks.MASON_TABLE.get()
        )
    );

    /** Nov 7 - the Honour set's display pieces (holders and relics); origin parts only. */
    /** Nov 8 - the inside of the Stone Storage Chest and the Lapis Inlaid Box (origin block only). */
    public static final BLibHolder<BlockEntityType<com.predator.common.gameplay.wright.piece.WrightStorageBlockEntity>> WRIGHT_STORAGE =
        create(
            "wright_storage",
            () -> BlockEntityType.Builder.of(
                com.predator.common.gameplay.wright.piece.WrightStorageBlockEntity::new,
                com.predator.common.gameplay.wright.piece.StonePieces.STORAGE.stream()
                    .map(holder -> (net.minecraft.world.level.block.Block) holder.get())
                    .toArray(net.minecraft.world.level.block.Block[]::new)
            )
        );

    /** Nov 8 - what players put on the shelves (origin block only). */
    public static final BLibHolder<BlockEntityType<com.predator.common.gameplay.wright.piece.WrightShelfBlockEntity>> WRIGHT_SHELF = create(
        "wright_shelf",
        () -> BlockEntityType.Builder.of(
            com.predator.common.gameplay.wright.piece.WrightShelfBlockEntity::new,
            com.predator.common.gameplay.wright.piece.StonePieces.SHELVES.stream()
                .map(holder -> (net.minecraft.world.level.block.Block) holder.get())
                .toArray(net.minecraft.world.level.block.Block[]::new)
        )
    );

    public static final BLibHolder<BlockEntityType<com.predator.common.gameplay.wright.display.DisplayBlockEntity>> DISPLAY = create(
        "display",
        () -> BlockEntityType.Builder.of(
            com.predator.common.gameplay.wright.display.DisplayBlockEntity::new,
            com.predator.common.gameplay.wright.display.DisplayBlocks.ALL.stream()
                .map(holder -> (net.minecraft.world.level.block.Block) holder.get())
                .toArray(net.minecraft.world.level.block.Block[]::new)
        )
    );

    /** Nov 7 - the Gatherer Station's slots and crucible. */
    public static final BLibHolder<BlockEntityType<com.predator.common.gameplay.gatherer.GathererStationBlockEntity>> GATHERER_STATION =
        create(
            "gatherer_station",
            () -> BlockEntityType.Builder.of(
                com.predator.common.gameplay.gatherer.GathererStationBlockEntity::new,
                com.predator.common.gameplay.gatherer.GathererBlocks.GATHERER_STATION.get()
            )
        );

    /** Nov 7 - every placed xeno skull, floor and wall, all fifteen castes. */
    public static final BLibHolder<BlockEntityType<com.predator.common.gameplay.wright.skull.XenoSkullBlockEntity>> XENO_SKULL = create(
        "xeno_skull",
        () -> BlockEntityType.Builder.of(
            com.predator.common.gameplay.wright.skull.XenoSkullBlockEntity::new,
            com.predator.common.gameplay.wright.skull.XenoSkulls.allSkullBlocks()
                .stream()
                .map(holder -> (net.minecraft.world.level.block.Block) holder.get())
                .toArray(net.minecraft.world.level.block.Block[]::new)
        )
    );

    /** Nov 7 - the three skull stands and the skull mounted on each. */
    public static final BLibHolder<BlockEntityType<com.predator.common.gameplay.wright.skull.TrophyStandBlockEntity>> TROPHY_STAND = create(
        "skull_stand",
        () -> BlockEntityType.Builder.of(
            com.predator.common.gameplay.wright.skull.TrophyStandBlockEntity::new,
            java.util.Arrays.stream(com.predator.common.gameplay.wright.skull.TrophyStandSize.values())
                .map(size -> (net.minecraft.world.level.block.Block) com.predator.common.gameplay.wright.skull.XenoSkulls.stand(size).get())
                .toArray(net.minecraft.world.level.block.Block[]::new)
        )
    );

    private static <T extends BlockEntity> BLibHolder<BlockEntityType<T>> create(
        String path,
        Supplier<BlockEntityType.Builder<T>> builder
    ) {
        return REGISTRY.createHolder(path, () -> builder.get().build(null));
    }

    public static void initialize() {
        REGISTRY.registerAll();
    }
}
