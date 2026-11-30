package com.predator.common.gameplay.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Nov 29 - Veritanium Shackles. Binding and freeing happen on the mob's own right-click (see Shackles), so they work on
 * every mob, even ones whose own right-click does something else.
 */
public class VeritaniumShacklesItem extends Item {

    public VeritaniumShacklesItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack stack,
        @NotNull TooltipContext context,
        @NotNull List<Component> tooltip,
        @NotNull TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("item.avp_predator.veritanium_shackles.bind").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.avp_predator.veritanium_shackles.free").withStyle(ChatFormatting.GRAY));
    }
}
