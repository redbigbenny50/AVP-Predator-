package com.predator.common.data.loot;

import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.List;

/**
 * What avp_predator adds to VANILLA chests, in one place for both loaders (Fabric adds the pools through its loot
 * event, NeoForge through its loot-load event).
 * <p>
 * [stated] Oct 24 - "add the music disc fragments for alien and pred to ancient city chests as well as dungeon chests
 * so vanilla sources have them." Until now the fragments only came from avp_human's chests, so a pack without avp_human
 * could never make the disc. Nine fragments make the disc:
 * </p>
 * <ul>
 * <li><b>Ancient city chests</b> - a {@value #ANCIENT_CITY_CHANCE} chance of 1-3 fragments per chest (rare, deep and
 * dangerous - like vanilla's own disc 5 fragments there).</li>
 * <li><b>Dungeon chests</b> - a {@value #DUNGEON_CHANCE} chance of 1-2.</li>
 * <li><b>Village chests</b> - Nov 30, [stated] the Hunter's Journal "will be found rarely in villages": a
 * {@value #VILLAGE_JOURNAL_CHANCE} chance of one, in every vanilla village chest (houses and workplaces). The
 * worshipper villages have no chests of their own yet, so they get none.</li>
 * </ul>
 * A pool of its own, so the chest's normal loot is untouched - chests may hold any number of items.
 */
public final class PredatorVanillaLoot {

    public static final float ANCIENT_CITY_CHANCE = 0.15F;

    public static final float DUNGEON_CHANCE = 0.10F;

    public static final float VILLAGE_JOURNAL_CHANCE = 0.03F;

    /** Every vanilla village chest: the five houses and the workplaces. */
    private static final java.util.Set<ResourceKey<LootTable>> VILLAGE_CHESTS = java.util.Set.of(
        BuiltInLootTables.VILLAGE_WEAPONSMITH,
        BuiltInLootTables.VILLAGE_TOOLSMITH,
        BuiltInLootTables.VILLAGE_ARMORER,
        BuiltInLootTables.VILLAGE_CARTOGRAPHER,
        BuiltInLootTables.VILLAGE_MASON,
        BuiltInLootTables.VILLAGE_SHEPHERD,
        BuiltInLootTables.VILLAGE_BUTCHER,
        BuiltInLootTables.VILLAGE_FLETCHER,
        BuiltInLootTables.VILLAGE_FISHER,
        BuiltInLootTables.VILLAGE_TANNERY,
        BuiltInLootTables.VILLAGE_TEMPLE,
        BuiltInLootTables.VILLAGE_DESERT_HOUSE,
        BuiltInLootTables.VILLAGE_PLAINS_HOUSE,
        BuiltInLootTables.VILLAGE_TAIGA_HOUSE,
        BuiltInLootTables.VILLAGE_SNOWY_HOUSE,
        BuiltInLootTables.VILLAGE_SAVANNA_HOUSE
    );

    private PredatorVanillaLoot() {}

    /** The extra pools for this table, or none. */
    public static List<LootPool.Builder> extraPools(ResourceKey<LootTable> key) {
        if (key.equals(BuiltInLootTables.ANCIENT_CITY)) {
            return List.of(fragments(ANCIENT_CITY_CHANCE, 1, 3));
        }
        if (key.equals(BuiltInLootTables.SIMPLE_DUNGEON)) {
            return List.of(fragments(DUNGEON_CHANCE, 1, 2));
        }
        if (VILLAGE_CHESTS.contains(key)) {
            return List.of(
                LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(LootItemRandomChanceCondition.randomChance(VILLAGE_JOURNAL_CHANCE))
                    .add(LootItem.lootTableItem(PredatorItems.HUNTERS_JOURNAL.get()))
            );
        }
        return List.of();
    }

    private static LootPool.Builder fragments(float chance, int min, int max) {
        return LootPool.lootPool()
            .setRolls(ConstantValue.exactly(1))
            .when(LootItemRandomChanceCondition.randomChance(chance))
            .add(
                LootItem.lootTableItem(PredatorItems.PREDATOR_MUSIC_DISC_1_FRAGMENT.get())
                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max)))
            );
    }
}
