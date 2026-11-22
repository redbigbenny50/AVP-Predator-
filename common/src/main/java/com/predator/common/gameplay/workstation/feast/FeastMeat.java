package com.predator.common.gameplay.workstation.feast;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Nov 8 - [stated] "Hunter feast using different" meats: each cooked meat on the platter adds its own buff (the
 * approved table). Up to three different meats per feast; every buff lasts 5 minutes.
 */
public enum FeastMeat {

    BEEF("beef", "+2 HEARTS", MobEffects.HEALTH_BOOST, Items.COOKED_BEEF),
    PORK("pork", "REGEN", MobEffects.REGENERATION, Items.COOKED_PORKCHOP),
    MUTTON("mutton", "RESIST", MobEffects.DAMAGE_RESISTANCE, Items.COOKED_MUTTON),
    CHICKEN("chicken", "SPEED", MobEffects.MOVEMENT_SPEED, Items.COOKED_CHICKEN),
    RABBIT("rabbit", "JUMP", MobEffects.JUMP, Items.COOKED_RABBIT),
    FISH("fish", "BREATHING", MobEffects.WATER_BREATHING, Items.COOKED_COD, Items.COOKED_SALMON);

    /** How many of a meat one feast takes. */
    public static final int PER_FEAST = 3;

    /** 5 minutes. */
    public static final int DURATION = 6000;

    private final String id;

    /** The Butcher screen's readout line; each fits its 65px. */
    private final String label;

    private final Holder<MobEffect> effect;

    private final List<Item> items;

    private final BooleanProperty property;

    FeastMeat(String id, String label, Holder<MobEffect> effect, Item... items) {
        this.id = id;
        this.label = label;
        this.effect = effect;
        this.items = List.of(items);
        this.property = BooleanProperty.create(id);
    }

    public String id() {
        return id;
    }

    public String label() {
        return label;
    }

    public Holder<MobEffect> effect() {
        return effect;
    }

    /** Whether the placed platter has this meat on it. */
    public BooleanProperty property() {
        return property;
    }

    public static @Nullable FeastMeat of(Item item) {
        for (var meat : values()) {
            if (meat.items.contains(item)) {
                return meat;
            }
        }

        return null;
    }

    public static @Nullable FeastMeat of(ItemStack stack) {
        return stack.isEmpty() ? null : of(stack.getItem());
    }
}
