package com.predator.common.gameplay.statue;

import com.predator.common.registry.init.PredatorDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Nov 8 - a Mason statue in hand: its footprint, and for the weapon statues the replica its weapon was carved as. */
public class StatueItem extends BlockItem {

    public StatueItem(StatueBlock block, Properties properties) {
        super(block, properties);
    }

    public StatueKind kind() {
        return ((StatueBlock) getBlock()).kind();
    }

    public static StatueReplica replica(ItemStack stack) {
        return StatueReplica.byId(stack.getOrDefault(PredatorDataComponents.STATUE_REPLICA.get(), StatueReplica.IRON.id()));
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack stack,
        @NotNull TooltipContext context,
        @NotNull List<Component> lines,
        @NotNull TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, lines, flag);
        var kind = kind();

        if (kind.replicas()) {
            lines.add(Component.translatable("item.avp_predator.statue.replica." + replica(stack).id()).withStyle(ChatFormatting.GRAY));
        }

        lines.add(
            Component.translatable("item.avp_predator.statue.size", kind.width(), kind.width(), kind.height())
                .withStyle(ChatFormatting.DARK_GRAY)
        );
    }
}
