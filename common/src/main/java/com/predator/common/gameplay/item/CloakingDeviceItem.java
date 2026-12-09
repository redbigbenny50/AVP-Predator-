package com.predator.common.gameplay.item;

import com.predator.common.gameplay.menu.GauntletContents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * The cloaking device. Used while a gauntlet is worn: if the gauntlet already has a cloak, the message names the
 * player's actual bound key ({@link Component#keybind}); if its housing is empty, one device is fitted into it. With no
 * gauntlet worn nothing changes.
 */
public class CloakingDeviceItem extends Item {

    public CloakingDeviceItem() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant());
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        var gauntlet = GauntletItem.equipped(player);

        // No gauntlet worn: unchanged behaviour.
        if (gauntlet.isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }

        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }

        var contents = new GauntletContents(gauntlet);
        var housing = contents.getItem(GauntletContents.CLOAK_SLOT);

        if (!housing.isEmpty()) {
            player.displayClientMessage(
                Component.translatable(
                    "gauntlet.avp_predator.cloak_already_fitted",
                    Component.keybind("key.avp_predator.toggle_gauntlet_cloak")
                ),
                true
            );

            return InteractionResultHolder.fail(stack);
        }

        // One device moves across, not the stack; the housing holds a single core.
        var fitted = stack.copyWithCount(1);

        contents.setItem(GauntletContents.CLOAK_SLOT, fitted);
        stack.shrink(1);

        player.displayClientMessage(
            Component.translatable(
                "gauntlet.avp_predator.cloak_fitted",
                Component.keybind("key.avp_predator.toggle_gauntlet_cloak")
            ),
            true
        );

        level.playSound(
            null,
            player.getX(),
            player.getY(),
            player.getZ(),
            SoundEvents.ARMOR_EQUIP_NETHERITE.value(),
            SoundSource.PLAYERS,
            0.7F,
            1.2F
        );

        return InteractionResultHolder.consume(stack);
    }
}
