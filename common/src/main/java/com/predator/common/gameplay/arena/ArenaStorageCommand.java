package com.predator.common.gameplay.arena;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;

import java.util.ArrayList;

/**
 * Nov 8 - {@code /avp arena storage}: [stated] "If for some reason you dont get your items back you can use the command
 * /avp arena storage to view your virtual chest and recover your items. This command should be usable even if commands
 * are off." No permission needed.
 * <p>
 * Opens a chest of the player's stored gear: take what you want, and whatever is left goes back into storage when the
 * chest closes. Refused during a fight - otherwise it would carry your own gear into the arena.
 */
public final class ArenaStorageCommand {

    private static final int ROWS = 6;

    private ArenaStorageCommand() {}

    public static LiteralArgumentBuilder<CommandSourceStack> create() {
        return LiteralArgumentBuilder.<CommandSourceStack>literal("avp")
            .then(
                Commands.literal("arena")
                    .then(Commands.literal("storage").executes(context -> open(context.getSource().getPlayerOrException())))
            );
    }

    private static int open(ServerPlayer player) {
        if (ArenaFightState.isFighting(player)) {
            player.displayClientMessage(
                Component.translatable("message.avp_predator.arena.storage_fighting").withStyle(ChatFormatting.RED),
                false
            );
            return 0;
        }

        var storage = ArenaStorage.get(player.server);
        var entries = new ArrayList<>(storage.of(player.getUUID()));

        if (entries.isEmpty()) {
            player.displayClientMessage(
                Component.translatable("message.avp_predator.arena.storage_empty").withStyle(ChatFormatting.GRAY),
                false
            );
            return 1;
        }

        // The first 54 show; any beyond stay stored and show next time.
        var shown = Math.min(entries.size(), ROWS * 9);
        var overflow = new ArrayList<>(entries.subList(shown, entries.size()));
        // ⚠ Write-through: every change to the view is written to storage at once, so storage and the view always
        // agree.
        // Taking the gear out of storage until the chest closed would lose it in a crash between the two.
        var view = new SimpleContainer(ROWS * 9) {

            private boolean filling = true;

            @Override
            public void setChanged() {
                super.setChanged();

                if (!filling) {
                    writeBack(this, player, overflow);
                }
            }

            @Override
            public void stopOpen(Player who) {
                super.stopOpen(who);
                writeBack(this, player, overflow);
                // ⚠ Only now may the stranded-gear sweep hand gear back: restoring while this chest showed the same
                // gear would give it twice (once into the inventory, once more when taken from the chest).
                ArenaStorage.viewing(player.getUUID(), false);
            }

            void filled() {
                filling = false;
            }
        };

        for (int i = 0; i < shown; i++) {
            view.setItem(i, entries.get(i).stack().copy());
        }

        view.filled();
        ArenaStorage.viewing(player.getUUID(), true);
        player.openMenu(
            new SimpleMenuProvider(
                (id, inventory, who) -> new ChestMenu(MenuType.GENERIC_9x6, id, inventory, view, ROWS),
                Component.translatable("container.avp_predator.arena_storage")
            )
        );
        return 1;
    }

    /** What is left in the view (arena-only items vanish), plus anything that did not fit, becomes the stored gear. */
    private static void writeBack(SimpleContainer view, ServerPlayer player, java.util.List<ArenaStorage.Stored> overflow) {
        var left = new ArrayList<ArenaStorage.Stored>();

        for (int slot = 0; slot < view.getContainerSize(); slot++) {
            var stack = view.getItem(slot);

            if (!stack.isEmpty() && !ArenaItems.isArenaItem(stack)) {
                left.add(new ArenaStorage.Stored(-1, stack.copy()));
            }
        }

        left.addAll(overflow);
        ArenaStorage.get(player.server).set(player.getUUID(), left);
    }
}
