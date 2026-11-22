package com.predator.common.gameplay.workstation.sharpen;

import com.predator.PredatorResources;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Nov 8 - the Metalsmith Table's sharpening. [stated] "Sharpening weapons i like" - any melee weapon, vanilla or
 * another mod's.
 * <ul>
 * <li>An edge adds damage for a number of hits, then wears off. Honing again replaces the edge, never stacks.</li>
 * <li>The bonus is added where vanilla adds enchantment damage ({@code EnchantmentHelper.modifyDamage}), which both a
 * player's and a mob's melee hit go through (checked in Player/ServerPlayer and Mob bytecode) - so a worshipper
 * warrior's honed spear hits harder too, and the bonus is scaled by the attack cooldown like Sharpness.</li>
 * <li>A hit is counted where vanilla wears the weapon ({@code ItemStack.hurtEnemy}) for players, and in the
 * worshipper's own attack for warriors.</li>
 * </ul>
 */
public final class Sharpening {

    /** Weapons a pack wants honable that the rules below miss. */
    public static final TagKey<Item> SHARPENABLE = TagKey.create(Registries.ITEM, PredatorResources.location("sharpenable"));

    public enum Edge {

        FLINT(() -> Items.FLINT, 1.0F, 32, "flint", "FLINT EDGE"),
        IRON(() -> Items.IRON_INGOT, 1.5F, 64, "iron", "IRON EDGE"),
        DIAMOND(() -> Items.DIAMOND, 2.0F, 96, "diamond", "DIAMOND EDGE"),
        VERITANIUM(PredatorItems.VERITANIUM_SHARD, 3.0F, 128, "veritanium", "SHARD EDGE");

        private final Supplier<? extends Item> material;

        private final float bonus;

        private final int hits;

        private final String id;

        /** The Metalsmith screen's heading; each fits its 72px readout in the vanilla font. */
        private final String label;

        Edge(Supplier<? extends Item> material, float bonus, int hits, String id, String label) {
            this.material = material;
            this.bonus = bonus;
            this.hits = hits;
            this.id = id;
            this.label = label;
        }

        public Item material() {
            return material.get();
        }

        public float bonus() {
            return bonus;
        }

        public int hits() {
            return hits;
        }

        public String id() {
            return id;
        }

        public String label() {
            return label;
        }

        public SharpEdge edge() {
            return new SharpEdge(bonus, hits, id);
        }

        public static @Nullable Edge of(ItemStack stack) {
            for (var edge : values()) {
                if (!stack.isEmpty() && stack.is(edge.material())) {
                    return edge;
                }
            }

            return null;
        }
    }

    private Sharpening() {}

    /**
     * Whether {@code stack} is a melee weapon: a sword, axe, trident or mace (or a subclass, which covers most modded
     * swords and axes), anything in {@link #SHARPENABLE}, or any single item that is not a digging tool and adds main
     * hand attack damage (the combi-stick, spears, the battleaxe and other mods' weapons).
     */
    public static boolean isWeapon(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        var item = stack.getItem();

        if (
            item instanceof SwordItem || item instanceof AxeItem || item instanceof TridentItem || item instanceof MaceItem || stack.is(
                SHARPENABLE
            )
        ) {
            return true;
        }

        if (item instanceof DiggerItem || stack.getMaxStackSize() > 1) {
            return false;
        }

        var modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);

        for (var entry : modifiers.modifiers()) {
            if (
                entry.attribute().is(Attributes.ATTACK_DAMAGE) && entry.slot().test(EquipmentSlot.MAINHAND) && entry.modifier().amount() > 0
            ) {
                return true;
            }
        }

        return false;
    }

    public static @Nullable SharpEdge edgeOf(ItemStack stack) {
        return stack.isEmpty() ? null : stack.get(PredatorDataComponents.SHARP_EDGE.get());
    }

    /** {@return a copy of {@code weapon} with {@code edge}'s fresh edge, replacing any old one} */
    public static ItemStack hone(ItemStack weapon, Edge edge) {
        var honed = weapon.copy();
        honed.set(PredatorDataComponents.SHARP_EDGE.get(), edge.edge());
        return honed;
    }

    /** The extra damage this weapon's edge adds, 0 when it has none. */
    public static float bonus(ItemStack weapon) {
        var edge = edgeOf(weapon);
        return edge == null || edge.hits() <= 0 ? 0.0F : edge.bonus();
    }

    /** One hit landed with {@code weapon}: wears its edge down, and removes it after the last hit. */
    public static void onHit(ItemStack weapon) {
        var edge = edgeOf(weapon);

        if (edge == null) {
            return;
        }

        var used = edge.used();

        if (used.hits() <= 0) {
            weapon.remove(PredatorDataComponents.SHARP_EDGE.get());
        } else {
            weapon.set(PredatorDataComponents.SHARP_EDGE.get(), used);
        }
    }

    /** The tooltip line: "Sharpened +2 (87 hits)". */
    public static @Nullable Component tooltip(ItemStack weapon) {
        var edge = edgeOf(weapon);

        if (edge == null || edge.hits() <= 0) {
            return null;
        }

        return Component.translatable("item.avp_predator.sharp_edge", format(edge.bonus()), edge.hits()).withStyle(ChatFormatting.AQUA);
    }

    /** 1.5 stays "1.5"; 2.0 shows as "2". */
    public static String format(float value) {
        return value == Math.rint(value) ? String.valueOf((int) value) : String.valueOf(value);
    }
}
