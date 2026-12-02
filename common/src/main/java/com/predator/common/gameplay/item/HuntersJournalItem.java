package com.predator.common.gameplay.item;

import com.predator.common.gameplay.journal.HuntersJournal;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 30 - the Hunter's Journal: use it to read. The screen is opened through {@link HuntersJournal#open()} rather than
 * named here, so this class stays safe to load on a dedicated server.
 */
public class HuntersJournalItem extends Item {

    public HuntersJournalItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(
        @NotNull Level level,
        @NotNull Player player,
        @NotNull InteractionHand hand
    ) {
        var stack = player.getItemInHand(hand);

        if (level.isClientSide) {
            HuntersJournal.open();
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
