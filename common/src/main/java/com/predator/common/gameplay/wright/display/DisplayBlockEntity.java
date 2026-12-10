package com.predator.common.gameplay.wright.display;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** The items on a display piece (origin part only), saved and sent to clients so they can draw them. */
public class DisplayBlockEntity extends BlockEntity {

    private final List<ItemStack> items = new ArrayList<>();

    public DisplayBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.DISPLAY.get(), pos, state);
    }

    public List<ItemStack> items() {
        return List.copyOf(items);
    }

    /** A relic's own items, built once: shown() runs every frame, and each build was a registry lookup per item. */
    private @org.jetbrains.annotations.Nullable List<ItemStack> relicItems;

    /** What to draw: a relic's own items, else what players put on it. */
    public List<ItemStack> shown() {
        if (getBlockState().getBlock() instanceof DisplayBlock block && block.layout().isRelic()) {
            if (relicItems == null) {
                relicItems = block.layout().fixed().stream().map(java.util.function.Supplier::get).toList();
            }

            return relicItems;
        }

        return items();
    }

    private int capacity() {
        return getBlockState().getBlock() instanceof DisplayBlock block ? block.layout().slots().size() : 0;
    }

    public boolean hasRoom() {
        return items.size() < capacity();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public void add(ItemStack stack) {
        items.add(stack);
        changed();
    }

    public ItemStack takeLast() {
        var out = items.remove(items.size() - 1);
        changed();
        return out;
    }

    private void changed() {
        setChanged();

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Saved entries for items whose mod is not installed: kept and written back, never shown or dropped. */
    private final ListTag itemsUnread = new ListTag();

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        var list = new ListTag();

        for (var stack : items) {
            list.add(stack.save(registries));
        }

        for (var entry : itemsUnread) {
            list.add(entry.copy());
        }

        tag.put("Items", list);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        itemsUnread.clear();
        var list = tag.getList("Items", Tag.TAG_COMPOUND);

        for (int i = 0; i < list.size(); i++) {
            var stack = ItemStack.parseOptional(registries, list.getCompound(i));

            if (!stack.isEmpty()) {
                items.add(stack);
            } else if (!list.getCompound(i).isEmpty()) {
                itemsUnread.add(list.getCompound(i).copy());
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
