package com.predator.common.gameplay.workstation.feast;

import com.predator.common.registry.init.PredatorDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Nov 8 - the Hunter's Feast in hand: names its buffs. Placing it sets the platter's meats from the stack. */
public class FeastPlatterItem extends BlockItem {

    public FeastPlatterItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack stack,
        @NotNull TooltipContext context,
        @NotNull List<Component> lines,
        @NotNull TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, lines, flag);
        var meats = stack.get(PredatorDataComponents.FEAST_MEATS.get());

        if (meats == null || meats.isEmpty()) {
            return;
        }

        for (var item : meats) {
            var meat = FeastMeat.of(item);

            if (meat != null) {
                lines.add(Component.translatable(meat.effect().value().getDescriptionId()).withStyle(ChatFormatting.BLUE));
            }
        }

        lines.add(
            Component.translatable("item.avp_predator.hunters_feast.servings", FeastPlatterBlock.SERVINGS).withStyle(ChatFormatting.GRAY)
        );
    }
}
