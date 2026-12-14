package com.predator.common.gameplay.wright.skull;

import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import org.jetbrains.annotations.NotNull;

/**
 * A boss head (Warden, Elder Guardian, Ravager Beast), placed like a skull. Being {@link Equipable} lets it go in the
 * head slot by click, shift-click or dispenser; worn, its item renderer draws it with the model's {@code head} display.
 */
public class TrophyHeadItem extends XenoSkullItem implements Equipable {

    /**
     * Vanilla's skull behaviour: put the head on the player, mob or armour stand in front, else keep it in the
     * dispenser (no item thrown out).
     */
    private static final DispenseItemBehavior EQUIP_FROM_DISPENSER = new OptionalDispenseItemBehavior() {

        @Override
        protected @NotNull ItemStack execute(@NotNull BlockSource source, @NotNull ItemStack stack) {
            this.setSuccess(ArmorItem.dispenseArmor(source, stack));
            return stack;
        }
    };

    public TrophyHeadItem(XenoSkullCaste caste, Block floor, Block wall, Properties properties) {
        super(caste, floor, wall, properties);
        // Registered as the item is built, the way vanilla's ArmorItem does it.
        DispenserBlock.registerBehavior(this, EQUIP_FROM_DISPENSER);
    }

    @Override
    public @NotNull EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }
}
