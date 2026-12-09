package com.predator.common.gameplay.arena;

import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.tag.PredatorItemTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TieredItem;

/**
 * What may go into arena loadouts and reward sets, and the arena-only mark their copies carry. Blocks and valuables are
 * never allowed; loadouts take anything else; rewards take only weapons, ammo, food, potions, healing items and the
 * {@code arena_rewards_allowed} tag.
 */
public final class ArenaItems {

    private ArenaItems() {}

    /**
     * Refused everywhere: blocks, valuables, the {@code arena_refused} tag, items holding other items or block/entity
     * data, and items that make an entity that outlives the fight (spawn eggs, mob buckets, boats, minecarts, armour
     * stands, hanging entities, end crystals).
     */
    public static boolean refused(ItemStack stack) {
        var item = stack.getItem();

        if (item instanceof BlockItem || stack.is(PredatorItemTags.ARENA_VALUABLES) || stack.is(PredatorItemTags.ARENA_REFUSED)) {
            return true;
        }

        if (
            stack.has(DataComponents.CONTAINER) || stack.has(DataComponents.BUNDLE_CONTENTS) || stack.has(DataComponents.BLOCK_ENTITY_DATA)
                || stack.has(DataComponents.ENTITY_DATA) || stack.has(DataComponents.BUCKET_ENTITY_DATA)
        ) {
            return true;
        }

        return item instanceof net.minecraft.world.item.SpawnEggItem || item instanceof net.minecraft.world.item.MobBucketItem
            || item instanceof net.minecraft.world.item.BoatItem || item instanceof net.minecraft.world.item.MinecartItem
            || item instanceof net.minecraft.world.item.ArmorStandItem || item instanceof net.minecraft.world.item.HangingEntityItem
            || item instanceof net.minecraft.world.item.EndCrystalItem;
    }

    public static boolean allowedInLoadout(ItemStack stack) {
        return !stack.isEmpty() && !refused(stack);
    }

    public static boolean allowedAsReward(ItemStack stack) {
        if (stack.isEmpty() || refused(stack)) {
            return false;
        }

        return stack.is(PredatorItemTags.ARENA_REWARDS_ALLOWED)
            || stack.is(PredatorItemTags.YAUTJA_HEALING_ITEMS)
            || stack.has(DataComponents.FOOD)
            || stack.has(DataComponents.POTION_CONTENTS)
            || stack.is(ItemTags.ARROWS)
            || stack.getItem() instanceof TieredItem
            || stack.getItem() instanceof ProjectileWeaponItem
            || stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)
            || stack.is(Items.TRIDENT) || stack.is(Items.MACE) || stack.is(Items.SHIELD);
    }

    /**
     * {@return a fresh arena-only copy of {@code template}}, or empty when the template is refused; old saves are
     * re-checked against the current rules.
     */
    public static ItemStack arenaCopy(ItemStack template) {
        if (template.isEmpty() || refused(template)) {
            return ItemStack.EMPTY;
        }

        var copy = template.copy();
        copy.set(PredatorDataComponents.ARENA_ITEM.get(), Unit.INSTANCE);
        return copy;
    }

    public static boolean isArenaItem(ItemStack stack) {
        return !stack.isEmpty() && stack.has(PredatorDataComponents.ARENA_ITEM.get());
    }
}
