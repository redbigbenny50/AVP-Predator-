package com.predator.common.gameplay.wright.skull;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Holds the one skull mounted on a stand, saved with the world and sent to clients so they can draw it. */
public class TrophyStandBlockEntity extends BlockEntity {

    private static final String SKULL_TAG = "Skull";

    private ItemStack skull = ItemStack.EMPTY;

    public TrophyStandBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.TROPHY_STAND.get(), pos, state);
    }

    public boolean hasSkull() {
        return !skull.isEmpty();
    }

    public @Nullable XenoSkullCaste caste() {
        return skull.getItem() instanceof XenoSkullItem item ? item.caste() : null;
    }

    public void setSkull(ItemStack stack) {
        skull = stack;
        changed();
    }

    public ItemStack takeSkull() {
        var out = skull;
        skull = ItemStack.EMPTY;
        changed();
        return out;
    }

    private void changed() {
        setChanged();

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The saved entry of an item from a mod that is not installed, kept until the slot is used. */
    private @org.jetbrains.annotations.Nullable net.minecraft.nbt.CompoundTag skullUnread;

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);

        if (!skull.isEmpty()) {
            tag.put(SKULL_TAG, skull.save(registries));
        } else if (skullUnread != null) {
            tag.put(SKULL_TAG, skullUnread.copy());
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        // Reset when absent: a client update after the skull was taken carries no tag.
        skull = tag.contains(SKULL_TAG) ? ItemStack.parseOptional(registries, tag.getCompound(SKULL_TAG)) : ItemStack.EMPTY;
        // An item whose mod is not installed reads as nothing: its saved entry is kept and written back while the
        // slot stays empty, so it returns if the mod does.
        skullUnread = skull.isEmpty() && tag.contains(SKULL_TAG, net.minecraft.nbt.Tag.TAG_COMPOUND) && !tag.getCompound(SKULL_TAG)
            .isEmpty()
                ? tag.getCompound(SKULL_TAG).copy()
                : null;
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
