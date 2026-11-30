package com.predator.common.gameplay.workstation;

import com.predator.common.gameplay.workstation.bounty.Bounties;
import com.predator.common.gameplay.workstation.bounty.BountyQuarry;
import com.predator.common.gameplay.wright.piece.StonePieces;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.PredatorMenuTypes;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Nov 8 - the Tracker Table: bounties, like an enchanting table. Every position is the approved mock's (176x182).
 * <ul>
 * <li>MAP (15,33): an empty map.</li>
 * <li>Three rows: the offered bounties (quarry, count, honor). Clicking one with a map in the slot turns one empty map
 * into that Bounty Map - in the slot if the map was the only one, otherwise into the player's inventory.</li>
 * <li>RANK shows the hunter's tier, which decides the bounties.</li>
 * </ul>
 * The offers are computed on the server and synced as data slots (quarry, count, honor per row, then the tier, then how
 * many bounties are left today).
 * <p>
 * Nov 29 - the honor is synced because the honor config can change it and a client's own config may differ; the daily
 * limit ([stated] 5 per in-game day) is checked here on the server and shown from the LEFT slot (-1 = no limit).
 */
public class TrackerMenu extends StationMenu {

    public static final int MAP = 0;

    private static final int ROW_DATA = 3;

    private static final int DATA_TIER = Bounties.OFFERS * ROW_DATA;

    private static final int DATA_LEFT = DATA_TIER + 1;

    private final ContainerData data;

    public TrackerMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, ContainerLevelAccess.NULL);
    }

    public TrackerMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
        super(PredatorMenuTypes.trackerTable(), containerId, inventory, access, 1, StonePieces.byId("tracker_table"));
        addSlot(new Slot(station, MAP, 15, 33) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.is(Items.MAP);
            }
        });
        addInventory(inventory);
        data = new SimpleContainerData(DATA_LEFT + 1);

        for (int row = 0; row < Bounties.OFFERS; row++) {
            data.set(row * ROW_DATA, -1);
        }

        data.set(DATA_LEFT, -1);

        if (inventory.player instanceof ServerPlayer serverPlayer) {
            refresh(serverPlayer);
        }

        addDataSlots(data);
    }

    private void refresh(ServerPlayer player) {
        var bounties = Bounties.get(player.server);
        var offers = bounties.offers(player.server, player.getUUID());

        for (int row = 0; row < Bounties.OFFERS; row++) {
            var offer = row < offers.size() ? offers.get(row) : null;
            data.set(row * ROW_DATA, offer == null ? -1 : offer.quarry().ordinal());
            data.set(row * ROW_DATA + 1, offer == null ? 0 : offer.need());
            data.set(row * ROW_DATA + 2, offer == null ? 0 : offer.quarry().honor());
        }

        data.set(DATA_TIER, Bounties.tier(player.server, player.getUUID()));
        data.set(DATA_LEFT, bounties.leftToday(player.server, player.getUUID()));
    }

    /** Keeps LEFT right while the table is open, so a new day shows without reopening it. */
    @Override
    public void broadcastChanges() {
        if (player instanceof ServerPlayer serverPlayer) {
            data.set(DATA_LEFT, Bounties.get(serverPlayer.server).leftToday(serverPlayer.server, serverPlayer.getUUID()));
        }

        super.broadcastChanges();
    }

    /** {@return the quarry offered in {@code row}, or null} */
    public @Nullable BountyQuarry quarry(int row) {
        var index = data.get(row * ROW_DATA);
        var all = BountyQuarry.values();
        return index >= 0 && index < all.length ? all[index] : null;
    }

    public int need(int row) {
        return data.get(row * ROW_DATA + 1);
    }

    /** {@return the honor the bounty in {@code row} pays} */
    public int honor(int row) {
        return data.get(row * ROW_DATA + 2);
    }

    /** {@return how many more bounties can be taken today, or -1 when there is no limit} */
    public int left() {
        return data.get(DATA_LEFT);
    }

    /** {@return whether a bounty can be taken right now: a map in the slot and the daily limit not reached} */
    public boolean canTake() {
        return hasMap() && left() != 0;
    }

    public int tier() {
        return Math.max(1, data.get(DATA_TIER));
    }

    public boolean hasMap() {
        return getSlot(MAP).getItem().is(Items.MAP);
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int row) {
        if (!(player instanceof ServerPlayer serverPlayer) || row < 0 || row >= Bounties.OFFERS || !hasMap()) {
            return false;
        }

        var bounties = Bounties.get(serverPlayer.server);

        // Nov 29 - the daily limit, checked on the server whatever the client shows.
        if (bounties.leftToday(serverPlayer.server, serverPlayer.getUUID()) == 0) {
            return false;
        }

        var offers = bounties.offers(serverPlayer.server, serverPlayer.getUUID());

        if (row >= offers.size()) {
            return false;
        }

        var map = new ItemStack(PredatorItems.BOUNTY_MAP.get());
        map.set(PredatorDataComponents.BOUNTY.get(), offers.get(row).bounty());
        station.removeItem(MAP, 1);

        if (station.getItem(MAP).isEmpty()) {
            station.setItem(MAP, map);
        } else if (!serverPlayer.getInventory().add(map)) {
            serverPlayer.drop(map, false);
        }

        bounties.took(serverPlayer.server, serverPlayer.getUUID());
        refresh(serverPlayer);
        access.execute(
            (level, pos) -> level.playSound(null, pos, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 1.0F, 1.0F)
        );
        broadcastChanges();
        return true;
    }
}
