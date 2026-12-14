package com.predator.common.gameplay.wright;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The Wright Table: an 18-slot store, four output slots and a one-design craft queue. Materials are checked when a run
 * starts and paid as each piece finishes, from the store then touching chests ({@link WrightTableSources}); a missing
 * material stops the run (MISSING), full outputs hold the piece (FULL), creative crafts free. Automation may fill the
 * store and empty the outputs only. Idle tables do nothing; containers are read only when a piece finishes.
 */
public class WrightTableBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {

    public static final int STORAGE_SLOTS = 18;

    public static final int OUTPUT_SLOTS = 4;

    public static final int FIRST_OUTPUT = STORAGE_SLOTS;

    public static final int ALL_SLOTS = STORAGE_SLOTS + OUTPUT_SLOTS;

    /** The most a single CRAFT may queue. */
    public static final int MAX_QUEUE = 64;

    public enum Status {
        IDLE,
        CRAFTING,
        MISSING,
        FULL
    }

    private static final int[] ALL_SLOT_INDICES = java.util.stream.IntStream.range(0, ALL_SLOTS).toArray();

    private final NonNullList<ItemStack> items = NonNullList.withSize(ALL_SLOTS, ItemStack.EMPTY);

    private int design = -1;

    /** The Mason's chosen weapon replica for the run (StatueReplica index); ignored by other tables. */
    private int replica = 1;

    private int remaining;

    private int progress;

    private boolean creative;

    private Status status = Status.IDLE;

    public WrightTableBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.WRIGHT_TABLE.get(), pos, state);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Crafting
    // ------------------------------------------------------------------------------------------------------------

    /** Which catalog this table works from: its block decides (Wright or Armorer). */
    public CatalogKind kind() {
        return CatalogKind.of(getBlockState().getBlock());
    }

    public void start(ServerLevel level, Player player, int designIndex, int count) {
        start(level, player, designIndex, count, replica);
    }

    public void start(ServerLevel level, Player player, int designIndex, int count, int replicaIndex) {
        replica = replicaIndex;
        var entry = kind().get(designIndex);

        if (entry == null || count <= 0) {
            return;
        }

        design = designIndex;
        remaining = Math.min(MAX_QUEUE, count);
        progress = 0;
        creative = player.getAbilities().instabuild;

        if (creative || canAfford(entry, WrightTableSources.touching(level, worldPosition))) {
            status = Status.CRAFTING;
        } else {
            status = Status.MISSING;
            remaining = 0;
        }

        setChanged();
    }

    public void stop() {
        remaining = 0;
        progress = 0;
        status = Status.IDLE;
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WrightTableBlockEntity table) {
        if (table.remaining <= 0 || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        if (table.progress < table.kind().craftTicks()) {
            table.progress++;
            return;
        }

        table.finishOne(serverLevel);
    }

    private void finishOne(ServerLevel level) {
        var entry = kind().get(design);

        if (entry == null) {
            stop();
            return;
        }

        var result = kind().result(entry, replica);

        if (!canFitOutput(result)) {
            status = Status.FULL;
            return;
        }

        if (!creative) {
            var sources = WrightTableSources.touching(level, worldPosition);

            if (!canAfford(entry, sources)) {
                status = Status.MISSING;
                remaining = 0;
                progress = 0;
                setChanged();
                return;
            }

            for (var cost : kind().costs(entry, replica)) {
                take(cost.asItem(), cost.count(), sources);
            }
        }

        insertOutput(result);
        remaining--;
        progress = 0;
        status = remaining > 0 ? Status.CRAFTING : Status.IDLE;
        setChanged();
    }

    private boolean canAfford(WrightCatalog.Design entry, List<Container> sources) {
        for (var cost : kind().costs(entry, replica)) {
            if (count(cost.asItem(), sources) < cost.count()) {
                return false;
            }
        }

        return true;
    }

    /** {@return how many of each cost line the store and the touching containers hold, in cost order} */
    public int[] have(WrightCatalog.Design entry, List<Container> sources) {
        return have(kind().costs(entry, replica), sources);
    }

    /** {@return how many of each of {@code costs} the store and the touching containers hold, in order} */
    public int[] have(List<WrightCatalog.Cost> costs, List<Container> sources) {
        var result = new int[costs.size()];

        for (int i = 0; i < costs.size(); i++) {
            result[i] = count(costs.get(i).asItem(), sources);
        }

        return result;
    }

    private int count(Item item, List<Container> sources) {
        var total = 0;

        for (int slot = 0; slot < STORAGE_SLOTS; slot++) {
            var stack = items.get(slot);

            if (stack.is(item)) {
                total += stack.getCount();
            }
        }

        for (var container : sources) {
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                var stack = container.getItem(slot);

                if (stack.is(item)) {
                    total += stack.getCount();
                }
            }
        }

        return total;
    }

    /** Takes {@code amount} of {@code item}: the table's own store first, then the touching containers in order. */
    private void take(Item item, int amount, List<Container> sources) {
        var left = amount;

        for (int slot = 0; slot < STORAGE_SLOTS && left > 0; slot++) {
            var stack = items.get(slot);

            if (stack.is(item)) {
                var used = Math.min(left, stack.getCount());
                stack.shrink(used);
                left -= used;
            }
        }

        for (var container : sources) {
            for (int slot = 0; slot < container.getContainerSize() && left > 0; slot++) {
                var stack = container.getItem(slot);

                if (stack.is(item)) {
                    var used = Math.min(left, stack.getCount());
                    container.removeItem(slot, used);
                    left -= used;
                }
            }

            container.setChanged();
        }
    }

    private boolean canFitOutput(ItemStack result) {
        for (int slot = FIRST_OUTPUT; slot < ALL_SLOTS; slot++) {
            var stack = items.get(slot);

            if (stack.isEmpty()) {
                return true;
            }

            if (ItemStack.isSameItemSameComponents(stack, result) && stack.getCount() + result.getCount() <= stack.getMaxStackSize()) {
                return true;
            }
        }

        return false;
    }

    private void insertOutput(ItemStack result) {
        for (int slot = FIRST_OUTPUT; slot < ALL_SLOTS; slot++) {
            var stack = items.get(slot);

            if (
                !stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, result)
                    && stack.getCount() + result.getCount() <= stack.getMaxStackSize()
            ) {
                stack.grow(result.getCount());
                return;
            }
        }

        for (int slot = FIRST_OUTPUT; slot < ALL_SLOTS; slot++) {
            if (items.get(slot).isEmpty()) {
                items.set(slot, result.copy());
                return;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Synced state
    // ------------------------------------------------------------------------------------------------------------

    public int progressPercent() {
        return remaining > 0 ? progress * 100 / kind().craftTicks() : 0;
    }

    public int queued() {
        return remaining;
    }

    public Status status() {
        return status;
    }

    public boolean isCrafting() {
        return remaining > 0;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Save / load
    // ------------------------------------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        net.minecraft.world.ContainerHelper.saveAllItems(tag, items, true, registries);
        tag.putInt("design", design);
        // By id as well: adding a design shifts every later index, so a saved index alone could craft the wrong piece.
        var entry = kind().get(design);

        if (entry != null) {
            tag.putString("design_id", entry.id());
        }

        tag.putInt("replica", replica);
        tag.putString("replica_id", com.predator.common.gameplay.statue.StatueReplica.byIndex(replica).id());
        tag.putInt("remaining", remaining);
        tag.putInt("progress", progress);
        tag.putBoolean("creative", creative);
        tag.putInt("status", status.ordinal());
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        items.replaceAll(stack -> ItemStack.EMPTY);
        net.minecraft.world.ContainerHelper.loadAllItems(tag, items, registries);
        // The id wins; the index is only read from saves made before ids were stored.
        if (tag.contains("design_id")) {
            var entry = kind().byId(tag.getString("design_id"));
            design = entry != null ? entry.index() : -1;
        } else {
            design = tag.getInt("design");
        }

        replica = tag.contains("replica_id")
            ? com.predator.common.gameplay.statue.StatueReplica.byId(tag.getString("replica_id")).ordinal()
            : tag.contains("replica") ? tag.getInt("replica") : 1;
        remaining = tag.getInt("remaining");
        progress = tag.getInt("progress");
        creative = tag.getBoolean("creative");
        var statuses = Status.values();
        var index = tag.getInt("status");
        status = index >= 0 && index < statuses.length ? statuses[index] : Status.IDLE;

        // A design removed by a later version: drop the run rather than craft nothing forever.
        if (kind().get(design) == null) {
            remaining = 0;
            status = Status.IDLE;
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Container
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public int getContainerSize() {
        return ALL_SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (var stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }

        return true;
    }

    @Override
    public @NotNull ItemStack getItem(int slot) {
        return slot >= 0 && slot < ALL_SLOTS ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public @NotNull ItemStack removeItem(int slot, int amount) {
        var taken = ContainerHelper.removeItem(items, slot, amount);

        if (!taken.isEmpty()) {
            setChanged();
        }

        return taken;
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        if (slot < 0 || slot >= ALL_SLOTS) {
            return;
        }

        items.set(slot, stack);
        stack.limitSize(getMaxStackSize(stack));
        setChanged();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public int @NotNull [] getSlotsForFace(@NotNull Direction side) {
        return ALL_SLOT_INDICES;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, @NotNull ItemStack stack, @Nullable Direction side) {
        return slot < STORAGE_SLOTS;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, @NotNull ItemStack stack, @NotNull Direction side) {
        return slot >= FIRST_OUTPUT;
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        return slot < STORAGE_SLOTS;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Menu
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public @NotNull Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, @NotNull Inventory inventory, @NotNull Player player) {
        return new WrightTableMenu(kind(), containerId, inventory, this);
    }
}
