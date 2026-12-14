package com.predator.common.gameplay.wright.piece;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;

/**
 * What players put on a shelf, one item per display spot (empty shows the spot's default group). Saved by spot number,
 * so an emptied middle spot stays empty; an item on a spot that no longer exists is kept as saved instead of crashing,
 * and dropped when the shelf is broken. An item whose mod is not installed is dropped on load. Synced to clients for
 * the renderer.
 */
public class WrightShelfBlockEntity extends BlockEntity {

    private ItemStack[] items;

    public WrightShelfBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.WRIGHT_SHELF.get(), pos, state);
        this.items = empty(spots(state));
    }

    private static int spots(BlockState state) {
        return state.getBlock() instanceof WrightPieceBlock piece ? piece.spec().slots().length : 0;
    }

    private static ItemStack[] empty(int size) {
        var array = new ItemStack[size];
        Arrays.fill(array, ItemStack.EMPTY);
        return array;
    }

    public int size() {
        return items.length;
    }

    /** The item in a spot, or EMPTY (also for a spot number out of range). */
    public ItemStack get(int spot) {
        return spot >= 0 && spot < items.length ? items[spot] : ItemStack.EMPTY;
    }

    /** Puts an item in a spot (EMPTY clears it) and returns what was there. */
    public ItemStack put(int spot, ItemStack stack) {
        if (spot < 0 || spot >= items.length) {
            return ItemStack.EMPTY;
        }

        var old = items[spot];
        items[spot] = stack == null ? ItemStack.EMPTY : stack;
        changed();
        return old;
    }

    /** Throws everything that was put on the shelf into the world (the shelf is going), off-shelf items included. */
    public void dropAll(Level level, BlockPos pos) {
        for (int i = 0; i < items.length; i++) {
            if (!items[i].isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), items[i]);
                items[i] = ItemStack.EMPTY;
            }
        }

        for (var entry : itemsOffShelf) {
            var stack = ItemStack.parseOptional(level.registryAccess(), (CompoundTag) entry);

            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }

        itemsOffShelf.clear();
    }

    private void changed() {
        setChanged();

        // A shelf with baked-in default groups (the potion shelf) shows them from its model only while untouched;
        // otherwise the model hides them and the renderer draws each empty spot's group.
        var state = getBlockState();

        if (level != null && !level.isClientSide && state.hasProperty(WrightPieceBlock.DECORATED)) {
            var untouched = Arrays.stream(items).allMatch(ItemStack::isEmpty);

            if (state.getValue(WrightPieceBlock.DECORATED) != untouched) {
                level.setBlock(worldPosition, state.setValue(WrightPieceBlock.DECORATED, untouched), Block.UPDATE_ALL);
            }
        }

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Saved items with no free spot (an update gave the shelf fewer): kept and written back, not deleted, and dropped
     * with the rest when the shelf is broken.
     */
    private final ListTag itemsOffShelf = new ListTag();

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        var list = new ListTag();

        for (int i = 0; i < items.length; i++) {
            // An empty stack cannot be encoded, so empty spots are not written.
            if (!items[i].isEmpty()) {
                var entry = new CompoundTag();
                entry.putInt("Slot", i);
                list.add(items[i].save(registries, entry));
            }
        }

        for (var entry : itemsOffShelf) {
            list.add(entry.copy());
        }

        tag.put("Items", list);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        items = empty(Math.max(items.length, spots(getBlockState())));
        var list = tag.getList("Items", Tag.TAG_COMPOUND);
        itemsOffShelf.clear();

        for (int i = 0; i < list.size(); i++) {
            var entry = list.getCompound(i);
            var spot = entry.getInt("Slot");

            // An item whose mod is not installed reads as empty and is dropped.
            var stack = ItemStack.parseOptional(registries, entry);

            if (stack.isEmpty()) {
                continue;
            }

            if (spot >= 0 && spot < items.length && items[spot].isEmpty()) {
                items[spot] = stack;
            } else {
                // A spot this shelf no longer has (an update gave it fewer), or one already filled: kept and written
                // back, not deleted.
                itemsOffShelf.add(entry.copy());
            }
        }
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
