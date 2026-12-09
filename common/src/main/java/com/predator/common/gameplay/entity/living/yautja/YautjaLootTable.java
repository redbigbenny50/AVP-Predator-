package com.predator.common.gameplay.entity.living.yautja;

import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.function.Function;

/**
 * What every yautja drops: 2-3 shards (plus Looting), exactly one weapon from a single weighted roll, sometimes some
 * ammo, and for an Elite a small chance of the Cloaking Device in its own pool. Armour comes only from Hunters
 * (Yautja.dropHunterArmourPiece); vanilla's held and worn equipment drops are off, so the weapon roll is the only
 * weapon. The Wolf's caster is a guaranteed pool of its own.
 */
public class YautjaLootTable {

    /**
     * The one weapon roll, out of 52: veritanium sword and axe ~19% each, battleaxe and veritanium bow ~12% each, smart
     * disc ~8%, combi stick, plasma sword, plasma bow, chain whip and veritanium whip ~6% each, the hand caster ~2%
     * (Blooded and up only). Shurikens are in the ammo roll, not here.
     */
    private static final int SWORD_WEIGHT = 10;

    private static final int AXE_WEIGHT = 10;

    private static final int BATTLEAXE_WEIGHT = 6;

    private static final int VERITANIUM_BOW_WEIGHT = 6;

    private static final int SMART_DISC_WEIGHT = 4;

    private static final int COMBI_STICK_WEIGHT = 3;

    private static final int PLASMA_SWORD_WEIGHT = 3;

    private static final int PLASMA_BOW_WEIGHT = 3;

    private static final int CHAIN_WHIP_WEIGHT = 3;

    /** The Veritanium Whip drops like the other weapons. */
    private static final int WHIP_WEIGHT = 3;

    /** The hand caster is a very rare drop. */
    private static final int HAND_CASTER_WEIGHT = 1;

    /** Ammo: darts most often; something about two kills in three. */
    private static final int DART_WEIGHT = 2;

    private static final int PELLET_WEIGHT = 1;

    private static final int ARROW_WEIGHT = 1;

    /** Shurikens (thrown) and plasma shurikens (fired from the gauntlet) are ammo. */
    private static final int SHURIKEN_WEIGHT = 1;

    private static final int PLASMA_SHURIKEN_WEIGHT = 1;

    /** A third of the ammo roll: ammo about two kills in three. */
    private static final int NO_AMMO_WEIGHT = 3;

    /** 1 kill in 20 of an Elite. */
    private static final float CLOAKING_DEVICE_CHANCE = 0.05F;

    public static final Function<HolderLookup.Provider, LootTable.Builder> LOOT_TABLE = provider -> LootTable.lootTable()
        .withPool(
            LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(
                    LootItem.lootTableItem(PredatorItems.VERITANIUM_SHARD.get())
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 3)))
                        .apply(EnchantedCountIncreaseFunction.lootingMultiplier(provider, UniformGenerator.between(0, 1)))
                )
        )
        .withPool(
            LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(PredatorItems.VERITANIUM_SWORD.get()).setWeight(SWORD_WEIGHT))
                .add(LootItem.lootTableItem(PredatorItems.VERITANIUM_AXE.get()).setWeight(AXE_WEIGHT))
                .add(LootItem.lootTableItem(PredatorItems.BATTLEAXE.get()).setWeight(BATTLEAXE_WEIGHT))
                .add(LootItem.lootTableItem(PredatorItems.VERITANIUM_BOW.get()).setWeight(VERITANIUM_BOW_WEIGHT))
                .add(LootItem.lootTableItem(PredatorItems.SMART_DISC.get()).setWeight(SMART_DISC_WEIGHT))
                .add(LootItem.lootTableItem(PredatorItems.COMBI_STICK.get()).setWeight(COMBI_STICK_WEIGHT))
                .add(LootItem.lootTableItem(PredatorItems.PLASMA_SWORD.get()).setWeight(PLASMA_SWORD_WEIGHT))
                .add(LootItem.lootTableItem(PredatorItems.PLASMA_BOW.get()).setWeight(PLASMA_BOW_WEIGHT))
                .add(LootItem.lootTableItem(PredatorItems.CHAIN_WHIP.get()).setWeight(CHAIN_WHIP_WEIGHT))
                .add(LootItem.lootTableItem(PredatorItems.WHIP.get()).setWeight(WHIP_WEIGHT))
                .add(
                    LootItem.lootTableItem(PredatorItems.HAND_CASTER.get())
                        .setWeight(HAND_CASTER_WEIGHT)
                        // Never the plain caster from the Wolf: it drops its own (the pool below).
                        .when(notTier("unblooded").and(notTier("youngblood")).and(notClass("wolf")))
                )
        )
        // The Wolf's caster is a guaranteed drop (+50% damage to xenomorphs, half the charge time). In the loot table
        // rather than dropped from code, so EMI Loot / JEI show it.
        .withPool(
            LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .when(isClass("wolf"))
                // Its own item (PredatorItems.WOLF_HAND_CASTER).
                .add(LootItem.lootTableItem(PredatorItems.WOLF_HAND_CASTER.get()))
        )
        .withPool(
            LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(
                    LootItem.lootTableItem(PredatorItems.VERITANIUM_DART.get())
                        .setWeight(DART_WEIGHT)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(4, 8)))
                )
                .add(
                    LootItem.lootTableItem(PredatorItems.FIRE_PELLET.get())
                        .setWeight(PELLET_WEIGHT)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 4)))
                )
                .add(
                    LootItem.lootTableItem(PredatorItems.VERITANIUM_ARROW.get())
                        .setWeight(ARROW_WEIGHT)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(4, 8)))
                )
                .add(
                    LootItem.lootTableItem(PredatorItems.SHURIKEN.get())
                        .setWeight(SHURIKEN_WEIGHT)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 4)))
                )
                .add(
                    LootItem.lootTableItem(PredatorItems.PLASMA_SHURIKEN.get())
                        .setWeight(PLASMA_SHURIKEN_WEIGHT)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))
                )
                .add(EmptyLootItem.emptyItem().setWeight(NO_AMMO_WEIGHT))
        )
        // The Elite's Cloaking Device, a rare extra on top of the weapon. In the loot table so EMI Loot / JEI show it.
        .withPool(
            LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .when(isTier("elite"))
                .when(
                    net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition.randomChance(CLOAKING_DEVICE_CHANCE)
                )
                .add(LootItem.lootTableItem(PredatorItems.CLOAKING_DEVICE.get()))
        );

    /** "This yautja's saved Tier is not {@code tier}" - read from its own data, as the loot table runs at its death. */
    private static net.minecraft.world.level.storage.loot.predicates.LootItemCondition.Builder notTier(String tier) {
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("Tier", tier);
        return net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition.invert(
            net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition.hasProperties(
                net.minecraft.world.level.storage.loot.LootContext.EntityTarget.THIS,
                net.minecraft.advancements.critereon.EntityPredicate.Builder.entity()
                    .nbt(new net.minecraft.advancements.critereon.NbtPredicate(tag))
            )
        );
    }

    /** "This yautja's saved Tier is {@code tier}" (YautjaTier.serializedName, lower case). */
    private static net.minecraft.world.level.storage.loot.predicates.LootItemCondition.Builder isTier(String tier) {
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("Tier", tier);
        return net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition.hasProperties(
            net.minecraft.world.level.storage.loot.LootContext.EntityTarget.THIS,
            net.minecraft.advancements.critereon.EntityPredicate.Builder.entity()
                .nbt(new net.minecraft.advancements.critereon.NbtPredicate(tag))
        );
    }

    /** "This yautja's saved Class is {@code yautjaClass}". */
    private static net.minecraft.world.level.storage.loot.predicates.LootItemCondition.Builder isClass(String yautjaClass) {
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("Class", yautjaClass);
        return net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition.hasProperties(
            net.minecraft.world.level.storage.loot.LootContext.EntityTarget.THIS,
            net.minecraft.advancements.critereon.EntityPredicate.Builder.entity()
                .nbt(new net.minecraft.advancements.critereon.NbtPredicate(tag))
        );
    }

    private static net.minecraft.world.level.storage.loot.predicates.LootItemCondition.Builder notClass(String yautjaClass) {
        return net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition.invert(isClass(yautjaClass));
    }

    private YautjaLootTable() {
        throw new UnsupportedOperationException();
    }
}
