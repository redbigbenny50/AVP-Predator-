package com.predator.common.gameplay.debug.yautja;

import com.predator.common.registry.tag.PredatorItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * A slot in the yautja's rack, with a whitelist: avp_predator:yautja_rack_items (weapons and ammunition) or anything
 * Yautja.isHealingItem accepts, never anything in yautja_forbidden (the hand caster). Shift-click goes through mayPlace
 * too. The screen is the only way to give a yautja an item; the hand has its own whitelist (YautjaHandSlot).
 */
public class YautjaGearSlot extends Slot {

    public YautjaGearSlot(Container container, int index, int x, int y) {
        super(container, index, x, y);
    }

    @Override
    public boolean mayPlace(@NotNull ItemStack stack) {
        return !stack.is(PredatorItemTags.YAUTJA_FORBIDDEN)
            && (stack.is(PredatorItemTags.YAUTJA_RACK_ITEMS)
                || com.predator.common.gameplay.entity.living.yautja.Yautja.isHealingItem(stack));
    }
}
