package com.predator.common.gameplay.workstation.bounty;

import com.predator.common.registry.init.PredatorDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Nov 8 - a Tracker bounty in hand: its quarry, progress and reward. Carry it while hunting; any kill counts. */
public class BountyMapItem extends Item {

    public BountyMapItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack stack,
        @NotNull TooltipContext context,
        @NotNull List<Component> lines,
        @NotNull TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, lines, flag);
        var bounty = stack.get(PredatorDataComponents.BOUNTY.get());
        var quarry = bounty == null ? null : BountyQuarry.byId(bounty.quarry());

        if (quarry == null) {
            return;
        }

        lines.add(
            Component.translatable("item.avp_predator.bounty_map.quarry", quarry.label(bounty.need())).withStyle(ChatFormatting.GOLD)
        );
        lines.add(
            Component.translatable("item.avp_predator.bounty_map.progress", bounty.done(), bounty.need()).withStyle(ChatFormatting.GRAY)
        );
        lines.add(Component.translatable("item.avp_predator.bounty_map.reward", bounty.honor()).withStyle(ChatFormatting.DARK_GREEN));
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return false;
    }
}
