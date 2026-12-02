package com.predator.common.gameplay.journal;

import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Nov 30 - the Hunter's Journal ("Among the Hunters", Dr. Asha Revna's field notes on the yautja): who gets one and how
 * it opens.
 * <ul>
 * <li>[stated] "a manual the player spawns with if predator is installed": every player is handed one copy, once. The
 * player tag makes it once per player, not once per join, and it travels with the player's save, so a relog gives no
 * second copy. A full inventory drops it at their feet rather than losing it, as avp_alien's field manual does.</li>
 * <li>It is handed over from the level tick, once a second, never at the moment the player is added to the world: by
 * then the player is fully joined, so the new stack reaches their screen with the rest of the inventory.</li>
 * <li>The screen is client-only, so it is reached through {@link #open()}, which the client fills in at start-up. This
 * class never names a client class, so it is safe on a dedicated server (and for datagen).</li>
 * </ul>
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
