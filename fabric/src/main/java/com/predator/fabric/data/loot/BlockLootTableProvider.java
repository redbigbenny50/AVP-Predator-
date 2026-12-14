package com.predator.fabric.data.loot;

import com.predator.common.registry.init.PredatorBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootTableProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;

public class BlockLootTableProvider extends FabricBlockLootTableProvider {

    private static final Set<Block> TOUCHED_ENTRIES = new HashSet<>();

    public BlockLootTableProvider(FabricDataOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
        super(dataOutput, registryLookup);
    }

    @Override
    public void generate() {
        generateSelfDrops();
    }

    private void generateSelfDrops() {
        dropSelf(PredatorBlocks.TRIP_MINE_BLOCK);
        // The Veritanium Block.
        dropSelf(PredatorBlocks.VERITANIUM_BLOCK);

        // The Wright Table and every piece of its furniture drop themselves.
        dropSelf(com.predator.common.gameplay.wright.WrightBlocks.WRIGHT_TABLE);
        dropSelf(com.predator.common.gameplay.wright.WrightBlocks.MASON_TABLE);
        dropSelf(com.predator.common.gameplay.wright.WrightBlocks.METALSMITH_TABLE);
        dropSelf(com.predator.common.gameplay.wright.WrightBlocks.ARMORER_TABLE);
        dropSelf(com.predator.common.gameplay.gatherer.GathererBlocks.GATHERER_STATION);

        // Display pieces drop once, from their origin part (part_x 0, part_y 0), like a bed's head.
        for (var holder : com.predator.common.gameplay.wright.display.DisplayBlocks.ALL) {
            add(
                holder,
                block -> net.minecraft.world.level.storage.loot.LootTable.lootTable()
                    .withPool(
                        applyExplosionCondition(
                            block,
                            net.minecraft.world.level.storage.loot.LootPool.lootPool()
                                .setRolls(net.minecraft.world.level.storage.loot.providers.number.ConstantValue.exactly(1.0F))
                                .add(
                                    net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(block)
                                        .when(
                                            net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition
                                                .hasBlockStateProperties(block)
                                                .setProperties(
                                                    net.minecraft.advancements.critereon.StatePropertiesPredicate.Builder.properties()
                                                        .hasProperty(com.predator.common.gameplay.wright.display.DisplayBlock.PART_X, 0)
                                                        .hasProperty(com.predator.common.gameplay.wright.display.DisplayBlock.PART_Y, 0)
                                                )
                                        )
                                )
                        )
                    )
            );
        }
        com.predator.common.gameplay.wright.WrightBlocks.DECOR.forEach(this::dropSelf);

        // Stone pieces drop once, from their origin part (part 0,0,0), mirrored or not. The test names only the part
        // states the piece has; a single-block piece has none and drops itself.
        for (var holder : com.predator.common.gameplay.wright.piece.StonePieces.ALL) {
            add(holder, block -> {
                var entry = dyedColour(block, net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(block));
                var origin = block instanceof com.predator.common.gameplay.wright.piece.WrightPieceBlock piece
                    ? piece.originProperties()
                    : null;

                if (origin != null) {
                    entry.when(
                        net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition
                            .hasBlockStateProperties(block)
                            .setProperties(origin)
                    );
                }

                return net.minecraft.world.level.storage.loot.LootTable.lootTable()
                    .withPool(
                        applyExplosionCondition(
                            block,
                            net.minecraft.world.level.storage.loot.LootPool.lootPool()
                                .setRolls(net.minecraft.world.level.storage.loot.providers.number.ConstantValue.exactly(1.0F))
                                .add(entry)
                        )
                    );
            });
        }

        // (the dyed colour rides on the item - see dyedColour)
        // Floor and wall skull both drop the one skull item; stands drop themselves (the block drops its mounted
        // skull).
        for (var caste : com.predator.common.gameplay.wright.skull.XenoSkullCaste.values()) {
            var item = com.predator.common.registry.init.item.PredatorBlockItems.XENO_SKULL_ITEMS.get(caste);
            dropOther(com.predator.common.gameplay.wright.skull.XenoSkulls.floor(caste), item);
            dropOther(com.predator.common.gameplay.wright.skull.XenoSkulls.wall(caste), item);
        }

        for (var size : com.predator.common.gameplay.wright.skull.TrophyStandSize.values()) {
            dropSelf(com.predator.common.gameplay.wright.skull.XenoSkulls.stand(size));
        }

        // A dye cauldron breaks back into a plain cauldron, like vanilla's water cauldron. The dye liquid has no loot.
        for (var color : net.minecraft.world.item.DyeColor.values()) {
            dropOther(com.predator.common.gameplay.dye.DyeBlocks.cauldron(color), () -> net.minecraft.world.item.Items.CAULDRON);
        }

        // The village set drops itself, a double slab two, like vanilla stone.
        PredatorBlocks.VILLAGE_FAMILIES.forEach(family -> {
            dropSelf(family.base());
            add(family.slab(), this::createSlabItemTable);
            dropSelf(family.stairs());
            dropSelf(family.wall());
        });
        PredatorBlocks.GLYPHS.forEach(this::dropSelf);
        PredatorBlocks.CHISELED.forEach(this::dropSelf);
        dropSelf(PredatorBlocks.GREY_VILLAGE_PILLAR);
        PredatorBlocks.BORDERS.forEach(this::dropSelf);
        // The placed gauntlet drops nothing as loot: mining it spills its contents and destroys the gauntlet.
        add(PredatorBlocks.GAUNTLET_BLOCK, block -> noDrop());
        // The arena altar drops once, from its centre; the totem from its lower half.
        add(
            com.predator.common.gameplay.arena.ArenaBlocks.ARENA_ALTAR,
            block -> LootTable.lootTable()
                .withPool(
                    applyExplosionCondition(
                        block,
                        net.minecraft.world.level.storage.loot.LootPool.lootPool()
                            .setRolls(net.minecraft.world.level.storage.loot.providers.number.ConstantValue.exactly(1))
                            .add(
                                net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(block)
                                    .when(
                                        net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition
                                            .hasBlockStateProperties(block)
                                            .setProperties(
                                                net.minecraft.advancements.critereon.StatePropertiesPredicate.Builder.properties()
                                                    .hasProperty(
                                                        com.predator.common.gameplay.arena.ArenaAltarBlock.PART,
                                                        com.predator.common.gameplay.arena.ArenaAltarBlock.CENTER
                                                    )
                                            )
                                    )
                            )
                    )
                )
        );
        add(
            com.predator.common.gameplay.arena.ArenaBlocks.ARENA_TOTEM,
            block -> createSinglePropConditionTable(
                block,
                com.predator.common.gameplay.arena.ArenaTotemBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
            )
        );
        // The ovomorph pedestal drops once, from its centre.
        add(
            com.predator.common.gameplay.pedestal.PedestalBlocks.OVOMORPH_PEDESTAL,
            block -> LootTable.lootTable()
                .withPool(
                    applyExplosionCondition(
                        block,
                        net.minecraft.world.level.storage.loot.LootPool.lootPool()
                            .setRolls(net.minecraft.world.level.storage.loot.providers.number.ConstantValue.exactly(1))
                            .add(
                                net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(block)
                                    // An egg left inside without avp_alien installed rides on the pedestal item.
                                    .apply(
                                        net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction
                                            .copyComponents(
                                                net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction.Source.BLOCK_ENTITY
                                            )
                                            .include(net.minecraft.core.component.DataComponents.CUSTOM_DATA)
                                    )
                                    .when(
                                        net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition
                                            .hasBlockStateProperties(block)
                                            .setProperties(
                                                net.minecraft.advancements.critereon.StatePropertiesPredicate.Builder.properties()
                                                    .hasProperty(com.predator.common.gameplay.pedestal.OvomorphPedestalBlock.PART_X, 1)
                                                    .hasProperty(com.predator.common.gameplay.pedestal.OvomorphPedestalBlock.PART_Z, 1)
                                            )
                                    )
                            )
                    )
                )
        );
        // A statue drops once, from its origin part, keeping the replica its weapon was carved as.
        for (var holder : com.predator.common.gameplay.statue.StatueBlocks.ALL) {
            add(
                holder,
                block -> LootTable.lootTable()
                    .withPool(
                        applyExplosionCondition(
                            block,
                            net.minecraft.world.level.storage.loot.LootPool.lootPool()
                                .setRolls(net.minecraft.world.level.storage.loot.providers.number.ConstantValue.exactly(1))
                                .add(
                                    net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(block)
                                        .apply(
                                            net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction
                                                .copyComponents(
                                                    net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction.Source.BLOCK_ENTITY
                                                )
                                                .include(com.predator.common.registry.init.PredatorDataComponents.STATUE_REPLICA.get())
                                        )
                                        .when(
                                            net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition
                                                .hasBlockStateProperties(block)
                                                .setProperties(
                                                    net.minecraft.advancements.critereon.StatePropertiesPredicate.Builder.properties()
                                                        .hasProperty(com.predator.common.gameplay.statue.StatueBlock.PART_X, 0)
                                                        .hasProperty(com.predator.common.gameplay.statue.StatueBlock.PART_Y, 0)
                                                        .hasProperty(com.predator.common.gameplay.statue.StatueBlock.PART_Z, 0)
                                                )
                                        )
                                )
                        )
                    )
            );
        }
        // The Hunter's Feast is eaten, not mined: like a cake it drops nothing.
        add(com.predator.common.gameplay.workstation.WorkstationBlocks.HUNTERS_FEAST, block -> noDrop());
        // The skinned corpse drops 12 rotten flesh and 6 bones on top of its spilled contents when broken or blown up;
        // not when it falls (moved) or is lost to the void.
        add(
            PredatorBlocks.SKINNED_CORPSE,
            block -> LootTable.lootTable()
                .withPool(fixed(net.minecraft.world.item.Items.ROTTEN_FLESH, CORPSE_ROTTEN_FLESH))
                .withPool(fixed(net.minecraft.world.item.Items.BONE, CORPSE_BONES))
        );
    }

    /** What a broken skinned corpse leaves of the body itself. */
    private static final int CORPSE_ROTTEN_FLESH = 12;

    private static final int CORPSE_BONES = 6;

    /** One pool that always drops exactly {@code count} of {@code item}. */
    private static net.minecraft.world.level.storage.loot.LootPool.Builder fixed(ItemLike item, int count) {
        return net.minecraft.world.level.storage.loot.LootPool.lootPool()
            .setRolls(net.minecraft.world.level.storage.loot.providers.number.ConstantValue.exactly(1))
            .add(
                net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(item)
                    .apply(
                        net.minecraft.world.level.storage.loot.functions.SetItemCountFunction.setCount(
                            net.minecraft.world.level.storage.loot.providers.number.ConstantValue.exactly(count)
                        )
                    )
            );
    }

    public void add(Supplier<? extends Block> blockSupplier, Function<Block, LootTable.Builder> factory) {
        var block = blockSupplier.get();
        add(block, factory);
        TOUCHED_ENTRIES.add(block);
    }

    public void dropOther(Supplier<? extends Block> blockSupplier, Supplier<? extends ItemLike> itemLikeSupplier) {
        var block = blockSupplier.get();
        dropOther(block, itemLikeSupplier.get());
        TOUCHED_ENTRIES.add(block);
    }

    public void dropSelf(Supplier<? extends Block> blockSupplier) {
        var block = blockSupplier.get();
        dropSelf(block);
        TOUCHED_ENTRIES.add(block);
    }

    /** A dyed furniture piece drops in its colour; a natural one drops plain, so it still stacks with fresh ones. */
    private static net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer.Builder<?> dyedColour(
        net.minecraft.world.level.block.Block block,
        net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer.Builder<?> entry
    ) {
        if (!(block instanceof com.predator.common.gameplay.wright.piece.DyeablePieceBlock)) {
            return entry;
        }

        return entry.apply(
            net.minecraft.world.level.storage.loot.functions.CopyBlockState.copyState(block)
                .copy(com.predator.common.gameplay.wright.piece.DyeablePieceBlock.COLOR)
                .when(
                    net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition.invert(
                        net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                            .setProperties(
                                net.minecraft.advancements.critereon.StatePropertiesPredicate.Builder.properties()
                                    .hasProperty(
                                        com.predator.common.gameplay.wright.piece.DyeablePieceBlock.COLOR,
                                        com.predator.common.gameplay.wright.piece.PieceColor.NATURAL
                                    )
                            )
                    )
                )
        );
    }
}
