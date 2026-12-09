package com.predator.common.gameplay.wright.skull;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

/**
 * A boss head (Warden, Elder Guardian, Ravager Beast), placed like a skull. Being {@link Equipable} lets it go in the
 * head slot by click, shift-click or dispenser; worn, its item renderer draws it with the model's {@code head} display.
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
