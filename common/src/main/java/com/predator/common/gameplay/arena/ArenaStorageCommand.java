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
 * {@code /avp arena storage}: opens a chest of the player's stored arena gear so lost items can be recovered. No
 * permission needed. Whatever is left goes back into storage when the chest closes. Refused during a fight.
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
        // What each chest slot started with, so gear left alone keeps the inventory slot it came from.
        var originals = new ArrayList<>(entries.subList(0, shown));
        // Write-through: every change to the view is written to storage at once, so a crash cannot lose gear that was
        // taken out of storage but not yet given back.
        var view = new SimpleContainer(ROWS * 9) {

            private boolean filling = true;

            @Override
            public void setChanged() {
                super.setChanged();

                if (!filling) {
                    writeBack(this, player, originals, overflow);
                }
            }

            @Override
            public void stopOpen(Player who) {
                super.stopOpen(who);
                writeBack(this, player, originals, overflow);
                // Only now may the stranded-gear sweep hand gear back; doing it while this chest showed the same gear
                // would give it twice.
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
        var opened = player.openMenu(
            new SimpleMenuProvider(
                (id, inventory, who) -> new ChestMenu(MenuType.GENERIC_9x6, id, inventory, view, ROWS),
                Component.translatable("container.avp_predator.arena_storage")
            )
        );

        // Marked after opening: openMenu first closes any storage chest already open, and that chest's stopOpen clears
        // the mark. Marked before, this chest would show the gear unmarked and the stranded-gear sweep could hand the
        // same gear back a second time.
        if (opened.isPresent()) {
            ArenaStorage.viewing(player.getUUID(), true);
        }
        return 1;
    }

    /**
     * What is left in the view (arena-only items vanish), plus anything that did not fit, becomes the stored gear. A
     * chest slot still holding the item it started with keeps that item's inventory slot; anything moved or put in goes
     * back anywhere free.
     */
    private static void writeBack(
        SimpleContainer view,
        ServerPlayer player,
        java.util.List<ArenaStorage.Stored> originals,
        java.util.List<ArenaStorage.Stored> overflow
    ) {
        var left = new ArrayList<ArenaStorage.Stored>();

        for (int slot = 0; slot < view.getContainerSize(); slot++) {
            var stack = view.getItem(slot);

            if (!stack.isEmpty() && !ArenaItems.isArenaItem(stack)) {
                var original = slot < originals.size() ? originals.get(slot) : null;
                var storedSlot = original != null && net.minecraft.world.item.ItemStack.isSameItemSameComponents(original.stack(), stack)
                    ? original.slot()
                    : -1;

                left.add(new ArenaStorage.Stored(storedSlot, stack.copy()));
            }
        }

        left.addAll(overflow);
        ArenaStorage.get(player.server).set(player.getUUID(), left);
    }
}
