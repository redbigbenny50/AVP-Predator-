package com.predator.common.gameplay.wright.skull;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 29 - a boss head (Warden, Elder Guardian, Ravager Beast). Placed like a skull, and worn in the helmet slot like a
 * vanilla mob head: being {@link Equipable} is what lets it go in the head slot, be shift-clicked there and be put on
 * by a dispenser (vanilla's Equipable.get checks the item first - verified in its bytecode). Worn, it is drawn by its
 * item renderer with the {@code head} display from his .bbmodel, because it is not a vanilla skull block.
 */
public class TrophyHeadItem extends XenoSkullItem implements Equipable {

    public TrophyHeadItem(XenoSkullCaste caste, Block floor, Block wall, Properties properties) {
        super(caste, floor, wall, properties);
    }

    @Override
    public @NotNull EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }
}
