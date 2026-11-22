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
 * Nov 8 - what may go into arena loadouts and reward sets, and the arena-only mark their copies carry.
 * <ul>
 * <li>Never: any block, any valuable ({@code arena_valuables}: diamonds, emeralds, gold, iron, netherite and kin).</li>
 * <li>Loadouts take anything else - armour, weapons, tools, food, potions, ammo.</li>
 * <li>Rewards take only weapons, ammo, food, potions, healing items and the {@code arena_rewards_allowed} tag.</li>
 * </ul>
 */
public final class ArenaItems {

    private ArenaItems() {}

    /**
     * Refused everywhere: blocks and valuables, and anything a copy of which could carry real things out of the arena -
     * items holding other items (bundles, anything with stored contents), items that make an entity that outlives the
     * fight (spawn eggs, mob buckets, boats, minecarts, armour stands, item frames, paintings, end crystals) and the
     * {@code arena_refused} tag (eggs, bottles o' enchanting, eyes of ender, leads, bundles; packs add more).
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
     * {@return a fresh arena-only copy of {@code template}} - or nothing when the template is refused (a loadout or
     * reward saved before a rule existed, or one a data pack has since refused: old saves are never trusted).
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
