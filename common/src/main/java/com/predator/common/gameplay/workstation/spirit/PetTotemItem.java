package com.predator.common.gameplay.workstation.spirit;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Nov 8 - a fallen pet's spirit, carved into a little totem. Bring it to a Shaman's Spirit Totem with a gold ingot to
 * call the pet back.
 */
public class PetTotemItem extends Item {

    public PetTotemItem(Properties properties) {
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
        var spirit = PetSpirits.spirit(stack);

        if (spirit == null) {
            return;
        }

        var type = PetSpirits.type(spirit);
        var kind = type.<Component>map(entityType -> entityType.getDescription()).orElse(Component.literal("?"));

        if (spirit.contains("CustomName") && context.registries() != null) {
            var name = Component.Serializer.fromJson(spirit.getString("CustomName"), context.registries());

            if (name != null) {
                lines.add(
                    name.copy()
                        .withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(" (").append(kind).append(")").withStyle(ChatFormatting.GRAY))
                );
                return;
            }
        }

        lines.add(kind.copy().withStyle(ChatFormatting.GOLD));
    }
}
