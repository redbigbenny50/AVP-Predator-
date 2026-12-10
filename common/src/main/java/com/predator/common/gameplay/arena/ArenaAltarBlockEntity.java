package com.predator.common.gameplay.arena;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The arena altar's data: its owner (or the {@code preset} flag that locks it), the border being chosen or the arena it
 * made, and its named loadouts and round rewards (templates only; nothing is stored or spent). All of it is saved.
 */
public class ArenaAltarBlockEntity extends BlockEntity implements com.blib.api.common.block.v1.StructurePlacedBlockEntity {

    public static final int MAX_LOADOUTS = 16;

    public static final int REWARD_SLOTS = 18;

    private @Nullable UUID owner;

    private boolean preset;

    private @Nullable UUID selector;

    private final List<BlockPos> selected = new ArrayList<>();

    private @Nullable UUID arena;

    private final List<ArenaLoadout> loadouts = new ArrayList<>();

    private final NonNullList<ItemStack> rewards = NonNullList.withSize(REWARD_SLOTS, ItemStack.EMPTY);

    public ArenaAltarBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.ARENA_ALTAR.get(), pos, state);
    }

    // ------------------------------------------------------------------------------------------------ ownership

    public @Nullable UUID owner() {
        return owner;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public boolean preset() {
        return preset;
    }

    public void setPreset(boolean preset) {
        this.preset = preset;
        setChanged();
    }

    /**
     * Only the owner may edit, and nobody may edit a preset altar. An altar with no owner (older, or structure-placed)
     * is claimed by the first player to edit it.
     */
    public boolean mayEdit(Player player) {
        if (preset) {
            return false;
        }

        if (owner == null) {
            setOwner(player.getUUID());
            return true;
        }

        return owner.equals(player.getUUID());
    }

    // ------------------------------------------------------------------------------------------------ border

    public @Nullable UUID selector() {
        return selector;
    }

    public List<BlockPos> selected() {
        return selected;
    }

    public @Nullable UUID arena() {
        return arena;
    }

    public void startSelecting(UUID player) {
        selector = player;
        selected.clear();
        setChanged();
    }

    public void clearSelecting() {
        selector = null;
        selected.clear();
        setChanged();
    }

    public void setArena(@Nullable UUID arena) {
        this.arena = arena;
        setChanged();
    }

    public void changed() {
        setChanged();
    }

    // ------------------------------------------------------------------------------------------------ loadouts and
    // rewards

    public List<ArenaLoadout> loadouts() {
        return loadouts;
    }

    public @Nullable ArenaLoadout loadout(int index) {
        return index >= 0 && index < loadouts.size() ? loadouts.get(index) : null;
    }

    public NonNullList<ItemStack> rewards() {
        return rewards;
    }

    public boolean hasRewards() {
        for (var reward : rewards) {
            if (!reward.isEmpty()) {
                return true;
            }
        }

        return false;
    }

    // ------------------------------------------------------------------------------------------------ saving

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);

        if (owner != null) {
            tag.putUUID("owner", owner);
        }

        tag.putBoolean("preset", preset);

        if (selector != null) {
            tag.putUUID("selector", selector);
        }

        if (arena != null) {
            tag.putUUID("arena", arena);
        }

        var list = new ListTag();

        // Also as offsets from the altar, so a choice in progress survives the altar being copied or moved.
        var offsets = new ListTag();

        for (var pos : selected) {
            list.add(NbtUtils.writeBlockPos(pos));
            var offset = pos.subtract(worldPosition);
            offsets.add(new net.minecraft.nbt.IntArrayTag(new int[] { offset.getX(), offset.getY(), offset.getZ() }));
        }

        tag.put("selected", list);
        tag.put("selectedOffsets", offsets);
        var loadoutList = new ListTag();

        for (var loadout : loadouts) {
            loadoutList.add(loadout.save(registries));
        }

        tag.put("loadouts", loadoutList);
        var rewardTag = new CompoundTag();
        com.blib.api.common.inventory.v1.UnreadItems.saveAllItems(rewardTag, rewards, true, registries, rewardsUnread);
        tag.put("rewards", rewardTag);
    }

    /** Saved entries for items whose mod is not installed: kept and written back, never shown or dropped. */
    private final net.minecraft.nbt.ListTag rewardsUnread = new net.minecraft.nbt.ListTag();

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        preset = tag.getBoolean("preset");
        selector = tag.hasUUID("selector") ? tag.getUUID("selector") : null;
        arena = tag.hasUUID("arena") ? tag.getUUID("arena") : null;
        selected.clear();

        if (tag.contains("selectedOffsets", Tag.TAG_LIST)) {
            for (var entry : tag.getList("selectedOffsets", Tag.TAG_INT_ARRAY)) {
                var offset = ((net.minecraft.nbt.IntArrayTag) entry).getAsIntArray();

                if (offset.length == 3) {
                    selected.add(worldPosition.offset(offset[0], offset[1], offset[2]));
                }
            }
        } else {
            for (var entry : tag.getList("selected", Tag.TAG_INT_ARRAY)) {
                var wrap = new CompoundTag();
                wrap.put("p", entry);
                NbtUtils.readBlockPos(wrap, "p").ifPresent(selected::add);
            }
        }

        loadouts.clear();

        for (var entry : tag.getList("loadouts", Tag.TAG_COMPOUND)) {
            if (loadouts.size() < MAX_LOADOUTS) {
                loadouts.add(ArenaLoadout.load((CompoundTag) entry, registries));
            }
        }

        rewards.clear();
        com.blib.api.common.inventory.v1.UnreadItems.loadAllItems(tag.getCompound("rewards"), rewards, registries, rewardsUnread);
    }

    /**
     * Placed by a structure: the saved owner, chooser and arena belong to the world it was built in, so the altar
     * starts unclaimed with nothing chosen.
     */
    @Override
    public void onStructurePlaced(net.minecraft.world.level.block.Mirror mirror, net.minecraft.world.level.block.Rotation rotation) {
        owner = null;
        selector = null;
        arena = null;
        selected.clear();
        setChanged();
    }
}
