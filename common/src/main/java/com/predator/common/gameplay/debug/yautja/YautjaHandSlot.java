package com.predator.common.gameplay.debug.yautja;

import com.predator.common.registry.tag.PredatorItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * The yautja's main-hand slot in its screen: a whitelist. Accepts only {@code avp_predator:yautja_hand_weapons}, never
 * anything in {@code yautja_forbidden} (which keeps the hand caster out).
 */
public class YautjaHandSlot extends Slot {

    public YautjaHandSlot(Container container, int index, int x, int y) {
        super(container, index, x, y);
    }

    @Override
    public boolean mayPlace(@NotNull ItemStack stack) {
        return stack.is(PredatorItemTags.YAUTJA_HAND_WEAPONS) && !stack.is(PredatorItemTags.YAUTJA_FORBIDDEN);
    }
}
