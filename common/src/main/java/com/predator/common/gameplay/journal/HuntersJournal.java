package com.predator.common.gameplay.journal;

import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Hunter's Journal (Dr. Asha Revna's field notes on the yautja): every player is given one copy, once (a player tag
 * in their save), from the level tick rather than on join so the stack reaches their screen; a full inventory drops it
 * at their feet. The screen is client-only, reached through {@link #open()} so this class is server-safe.
 */
public final class HuntersJournal {

    /** On a player who has already been given their journal. */
    public static final String GRANT_TAG = "avp_predator.hunters_journal_received";

    private static Runnable opener = () -> {};

    private HuntersJournal() {}

    /** Client start-up only: how to open the journal screen. */
    public static void installOpener(Runnable screenOpener) {
        opener = screenOpener;
    }

    /** Opens the journal screen. Client side; does nothing on a server. */
    public static void open() {
        opener.run();
    }

    /** Once a second per level: gives each player there their journal if they have never had one. */
    public static void tickLevel(Level level) {
        if (!(level instanceof ServerLevel serverLevel) || serverLevel.getGameTime() % 20L != 0L) {
            return;
        }

        for (var player : serverLevel.players()) {
            grantIfNeeded(player);
        }
    }

    public static void grantIfNeeded(ServerPlayer player) {
        if (player == null || !player.isAlive() || player.getTags().contains(GRANT_TAG)) {
            return;
        }

        var journal = new ItemStack(PredatorItems.HUNTERS_JOURNAL.get());

        if (!player.getInventory().add(journal)) {
            player.drop(journal, false);
        }

        player.addTag(GRANT_TAG);
    }
}
