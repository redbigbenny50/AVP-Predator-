package com.predator.common.gameplay.wright;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The Wright Table's menu. All positions are the approved mock's (320x300 screen).
 * <p>
 * The screen talks to the server only through vanilla menu buttons ({@link #clickMenuButton}) - no new packets. The
 * selected design, the count and the material HAVE counts live here on the server and sync as data slots.
 */
public class WrightTableMenu extends AbstractContainerMenu {

    // Button ids.
    public static final int COUNT_DOWN = 10;

    public static final int COUNT_UP = 11;

    public static final int CRAFT = 14;

    public static final int STOP = 15;

    public static final int SELECT = 1000;

    /** Nov 8 - the Mason's STONE / IRON / GOLD toggle: REPLICA + 0, 1 or 2. */
    public static final int REPLICA = 20;

    // Slot positions (each item's top-left; its frame is drawn 1px outside).
    public static final int STORAGE_X = 79;

    public static final int STORAGE_Y = 165;

    public static final int INVENTORY_X = 79;

    public static final int INVENTORY_Y = 216;

    public static final int HOTBAR_Y = 274;

    public static final int OUTPUT_X = 263;

    public static final int OUTPUT_Y = 206;

    public static final int MENU_FIRST_OUTPUT = WrightTableBlockEntity.STORAGE_SLOTS;

    public static final int MENU_FIRST_INVENTORY = WrightTableBlockEntity.ALL_SLOTS;

    /** How often (ticks) the touching containers are re-read for the HAVE counts and the link count. */
    private static final int REFRESH_TICKS = 10;

    private static final int DATA_HAVE = 7;

    private static final int DATA_SIZE = DATA_HAVE + WrightCatalog.MAX_PARTS;

    private final ContainerData data;

    private final CatalogKind kind;

    private final @Nullable WrightTableBlockEntity table;

    private final Player player;

    private int count = 1;

    private int selected = -1;

    private int linked;

    /** The chosen statue replica (StatueReplica index); iron by default, as the approved statues show. */
    private int replica = 1;

    private final int[] have = new int[WrightCatalog.MAX_PARTS];

    private long lastRefresh = Long.MIN_VALUE / 2;

    /** Client side: the screen's copy, filled by the data slots. */
    public WrightTableMenu(int containerId, Inventory inventory) {
        this(CatalogKind.WRIGHT, containerId, inventory, null);
    }

    /** Client side, Nov 8: the Armorer Table's copy (its own menu type, so the client knows the catalog). */
    public static WrightTableMenu armorer(int containerId, Inventory inventory) {
        return new WrightTableMenu(CatalogKind.ARMORER, containerId, inventory, null);
    }

    /** Client side, Nov 8: the Mason Table's copy. */
    public static WrightTableMenu mason(int containerId, Inventory inventory) {
        return new WrightTableMenu(CatalogKind.MASON, containerId, inventory, null);
    }

    public WrightTableMenu(CatalogKind kind, int containerId, Inventory inventory, @Nullable WrightTableBlockEntity table) {
        super(kind.menuType(), containerId);
        this.kind = kind;
        this.table = table;
        this.player = inventory.player;
        this.data = table == null ? new SimpleContainerData(DATA_SIZE) : new ContainerData() {

            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> table.progressPercent();
                    case 1 -> table.status().ordinal();
                    case 2 -> table.queued();
                    case 3 -> count;
                    case 4 -> selected;
                    case 5 -> linked;
                    case 6 -> replica;
                    // ⚠ Vanilla sends data slots as SHORTS: a count past 32767 would wrap negative, so it is capped.
                    default -> Math.min(Short.MAX_VALUE, have[index - DATA_HAVE]);
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return DATA_SIZE;
            }
        };

        Container container = table == null ? new SimpleContainer(WrightTableBlockEntity.ALL_SLOTS) : table;

        for (int slot = 0; slot < WrightTableBlockEntity.STORAGE_SLOTS; slot++) {
            addSlot(new Slot(container, slot, STORAGE_X + (slot % 9) * 18, STORAGE_Y + (slot / 9) * 18));
        }

        for (int slot = 0; slot < WrightTableBlockEntity.OUTPUT_SLOTS; slot++) {
            addSlot(
                new Slot(container, WrightTableBlockEntity.FIRST_OUTPUT + slot, OUTPUT_X + (slot % 2) * 18, OUTPUT_Y + (slot / 2) * 18) {

                    @Override
                    public boolean mayPlace(@NotNull ItemStack stack) {
                        return false;
                    }
                }
            );
        }

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }

        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, HOTBAR_Y));
        }

        addDataSlots(data);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Synced values (read by the screen)
    // ------------------------------------------------------------------------------------------------------------

    public int progress() {
        return data.get(0);
    }

    /** Which catalog this menu shows. */
    public CatalogKind kind() {
        return kind;
    }

    public WrightTableBlockEntity.Status status() {
        var values = WrightTableBlockEntity.Status.values();
        var index = data.get(1);
        return index >= 0 && index < values.length ? values[index] : WrightTableBlockEntity.Status.IDLE;
    }

    public int queued() {
        return data.get(2);
    }

    public int count() {
        return Math.max(1, data.get(3));
    }

    public int selected() {
        return data.get(4);
    }

    public int linked() {
        return data.get(5);
    }

    /** The chosen statue replica (StatueReplica index). */
    public int replica() {
        return data.get(6);
    }

    public int have(int part) {
        return part >= 0 && part < WrightCatalog.MAX_PARTS ? data.get(DATA_HAVE + part) : 0;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Buttons
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        if (table == null || !(player.level() instanceof ServerLevel level)) {
            return false;
        }

        if (id == COUNT_DOWN) {
            count = Math.max(1, count - 1);
        } else if (id == COUNT_UP) {
            count = Math.min(WrightTableBlockEntity.MAX_QUEUE, count + 1);
        } else if (id == CRAFT) {
            if (selected >= 0 && !table.isCrafting()) {
                table.start(level, player, selected, count, replica);
            }
        } else if (id >= REPLICA && id < REPLICA + 3) {
            replica = id - REPLICA;
        } else if (id == STOP) {
            table.stop();
        } else if (id >= SELECT && id - SELECT < kind.designs().size()) {
            selected = id - SELECT;
        } else {
            return false;
        }

        // Re-read the materials straight away so the panel answers the click on the next sync.
        lastRefresh = Long.MIN_VALUE / 2;
        return true;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Refresh: one read of the touching containers, shared by the link count and the HAVE counts
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public void broadcastChanges() {
        if (table != null && player.level() instanceof ServerLevel level) {
            var now = level.getGameTime();

            if (now - lastRefresh >= REFRESH_TICKS) {
                lastRefresh = now;
                refresh(level);
            }
        }

        super.broadcastChanges();
    }

    private void refresh(ServerLevel level) {
        if (table == null) {
            return;
        }

        var sources = WrightTableSources.touching(level, table.getBlockPos());
        linked = sources.size();
        java.util.Arrays.fill(have, 0);
        var entry = kind.get(selected);

        if (entry != null) {
            var counts = table.have(kind.costs(entry, replica), sources);
            System.arraycopy(counts, 0, have, 0, Math.min(counts.length, have.length));
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Shift-click: table slots go to the player; player slots go to the store
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        var slot = slots.get(index);

        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        var stack = slot.getItem();
        var original = stack.copy();

        if (index < MENU_FIRST_INVENTORY) {
            if (!moveItemStackTo(stack, MENU_FIRST_INVENTORY, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, MENU_FIRST_OUTPUT, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }

        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return table == null || (!table.isRemoved() && table.getLevel() == player.level()
            && player.canInteractWithBlock(table.getBlockPos(), 4.0D));
    }
}
