package com.predator.common.gameplay.gatherer;

import com.predator.common.gameplay.dye.DyeItems;
import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The Gatherer Station's slots and crucible. The mortar grinds one dye at a time ({@link #GRIND_TICKS}) into
 * {@link #MB_PER_DYE} of that colour; the crucible holds one colour, up to {@link #CAPACITY}. Each bucket's worth turns
 * an empty bucket into a dye bucket when the output is free; EMPTY pours it out. Hoppers put dyes and buckets in from
 * the sides or top and take dye buckets from the bottom. Costs nothing unless there is a dye to grind or bucket to
 * fill.
 */
public class GathererStationBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {

    public static final int SLOT_DYE = 0;

    public static final int SLOT_BUCKET = 1;

    public static final int SLOT_OUTPUT = 2;

    public static final int SLOT_COUNT = 3;

    public static final int MB_PER_DYE = 250;

    public static final int MB_PER_BUCKET = 1000;

    public static final int CAPACITY = 4000;

    public static final int GRIND_TICKS = 40;

    private static final int[] TOP_AND_SIDES = { SLOT_DYE, SLOT_BUCKET };

    private static final int[] BOTTOM = { SLOT_OUTPUT };

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);

    private @Nullable DyeColor color;

    private int amount;

    private int grind;

    public GathererStationBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.GATHERER_STATION.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GathererStationBlockEntity station) {
        station.tick();
    }

    private void tick() {
        var changed = grindStep();
        changed |= fillStep();

        if (changed) {
            setChanged();
        }
    }

    /** Grinds the dye in the slot one tick further; finishing adds its liquid. */
    private boolean grindStep() {
        var dye = items.get(SLOT_DYE);

        if (!(dye.getItem() instanceof DyeItem dyeItem) || !accepts(dyeItem.getDyeColor())) {
            if (grind != 0) {
                grind = 0;
                return true;
            }

            return false;
        }

        if (++grind < GRIND_TICKS) {
            return false;
        }

        grind = 0;
        dye.shrink(1);
        color = dyeItem.getDyeColor();
        amount += MB_PER_DYE;
        return true;
    }

    /** One empty bucket becomes one full dye bucket whenever a bucket's worth is waiting and the output is free. */
    private boolean fillStep() {
        if (color == null || amount < MB_PER_BUCKET || !items.get(SLOT_BUCKET).is(Items.BUCKET) || !items.get(SLOT_OUTPUT).isEmpty()) {
            return false;
        }

        items.get(SLOT_BUCKET).shrink(1);
        items.set(SLOT_OUTPUT, new ItemStack(DyeItems.bucket(color).get()));
        amount -= MB_PER_BUCKET;

        if (amount == 0) {
            color = null;
        }

        return true;
    }

    /** Whether one more dye of this colour can go in: same colour (or empty) and room for it. */
    private boolean accepts(DyeColor dyeColor) {
        return (color == null || color == dyeColor) && amount + MB_PER_DYE <= CAPACITY;
    }

    /** EMPTY: the crucible is poured out. */
    public void empty() {
        color = null;
        amount = 0;
        grind = 0;
        setChanged();
    }

    public @Nullable DyeColor color() {
        return color;
    }

    public int amount() {
        return amount;
    }

    public int grindPercent() {
        return grind * 100 / GRIND_TICKS;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Saving
    // ---------------------------------------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        com.blib.api.common.inventory.v1.UnreadItems.saveAllItems(tag, items, true, registries, itemsUnread);
        tag.putInt("Amount", amount);
        tag.putInt("Grind", grind);

        if (color != null) {
            tag.putString("Color", color.getName());
        }
    }

    /** Saved entries for items whose mod is not installed: kept and written back, never shown or dropped. */
    private final net.minecraft.nbt.ListTag itemsUnread = new net.minecraft.nbt.ListTag();

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        com.blib.api.common.inventory.v1.UnreadItems.loadAllItems(tag, items, registries, itemsUnread);
        amount = Math.max(0, Math.min(CAPACITY, tag.getInt("Amount")));
        grind = Math.max(0, Math.min(GRIND_TICKS, tag.getInt("Grind")));
        color = tag.contains("Color") ? DyeColor.byName(tag.getString("Color"), null) : null;

        if (color == null) {
            amount = 0;
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Container
    // ---------------------------------------------------------------------------------------------------------------

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public @NotNull ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public @NotNull ItemStack removeItem(int slot, int count) {
        var out = ContainerHelper.removeItem(items, slot, count);

        if (!out.isEmpty()) {
            setChanged();
        }

        return out;
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        items.set(slot, stack);
        stack.limitSize(getMaxStackSize(stack));
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        return switch (slot) {
            case SLOT_DYE -> stack.getItem() instanceof DyeItem;
            case SLOT_BUCKET -> stack.is(Items.BUCKET);
            default -> false;
        };
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return net.minecraft.world.Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public int @NotNull [] getSlotsForFace(@NotNull Direction side) {
        return side == Direction.DOWN ? BOTTOM : TOP_AND_SIDES;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, @NotNull ItemStack stack, @Nullable Direction side) {
        return side != Direction.DOWN && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, @NotNull ItemStack stack, @NotNull Direction side) {
        return side == Direction.DOWN && slot == SLOT_OUTPUT;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Menu
    // ---------------------------------------------------------------------------------------------------------------

    @Override
    public @NotNull Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, @NotNull Inventory inventory, @NotNull Player player) {
        return new GathererStationMenu(containerId, inventory, this);
    }
}
