package com.predator.common.gameplay.wright.piece;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * The inside of a storage piece (Stone Storage Chest and Sarcophagus: 27 slots, Lapis Inlaid Box: 9). Lives on the
 * piece's origin block only, opens vanilla's chest screen, and works with hoppers like any container.
 * <p>
 * Nov 10 - it counts who has it open, as a vanilla chest does ({@link ContainerOpenersCounter}), so the sarcophagus's
 * lid can slide: on the first opener and the last closer the sarcophagus grinds ({@link SarcophagusBlock#playLidSound})
 * and sends the open count to clients as a block event, which drives {@link #lidOpenness}. The other storage pieces
 * have no lid: for them the count only fires vanilla's container open/close game events.
 */
public class WrightStorageBlockEntity extends RandomizableContainerBlockEntity {

    /** The block event carrying the open count to clients - the same id vanilla's chest uses. */
    private static final int LID_EVENT = 1;

    private NonNullList<ItemStack> items;

    private final ChestLidController lid = new ChestLidController();

    private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {

        @Override
        protected void onOpen(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state) {
            if (state.getBlock() instanceof SarcophagusBlock) {
                SarcophagusBlock.playLidSound(level, pos, state);
            }
        }

        @Override
        protected void onClose(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state) {
            if (state.getBlock() instanceof SarcophagusBlock) {
                SarcophagusBlock.playLidSound(level, pos, state);
            }
        }

        @Override
        protected void openerCountChanged(
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull BlockState state,
            int count,
            int openCount
        ) {
            if (state.getBlock() instanceof SarcophagusBlock) {
                level.blockEvent(pos, state.getBlock(), LID_EVENT, openCount);
            }
        }

        @Override
        protected boolean isOwnContainer(@NotNull Player player) {
            return player.containerMenu instanceof ChestMenu menu && menu.getContainer() == WrightStorageBlockEntity.this;
        }
    };

    public WrightStorageBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.WRIGHT_STORAGE.get(), pos, state);
        this.items = NonNullList.withSize(slots(state), ItemStack.EMPTY);
    }

    private static int slots(BlockState state) {
        return state.getBlock() instanceof WrightPieceBlock piece && piece.spec().storage() > 0 ? piece.spec().storage() : 27;
    }

    @Override
    protected @NotNull Component getDefaultName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    @Override
    protected @NotNull NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(@NotNull NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    protected @NotNull AbstractContainerMenu createMenu(int containerId, @NotNull Inventory inventory) {
        // Vanilla's own chest screens: one row for the 9-slot box, three for the 27-slot chest.
        return items.size() <= 9
            ? new ChestMenu(MenuType.GENERIC_9x1, containerId, inventory, this, 1)
            : ChestMenu.threeRows(containerId, inventory, this);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);

        if (!tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, items, registries);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);

        if (!trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, items, registries);
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Who has it open, and the sarcophagus lid
    // ---------------------------------------------------------------------------------------------------------------

    @Override
    public void startOpen(@NotNull Player player) {
        if (!remove && !player.isSpectator() && getLevel() != null) {
            openers.incrementOpeners(player, getLevel(), getBlockPos(), getBlockState());
        }
    }

    @Override
    public void stopOpen(@NotNull Player player) {
        if (!remove && !player.isSpectator() && getLevel() != null) {
            openers.decrementOpeners(player, getLevel(), getBlockPos(), getBlockState());
        }
    }

    /**
     * Re-counts the players who still have it open - scheduled by the counter, run from {@link SarcophagusBlock}'s
     * tick.
     */
    public void recheckOpen() {
        if (!remove && getLevel() != null) {
            openers.recheckOpeners(getLevel(), getBlockPos(), getBlockState());
        }
    }

    @Override
    public boolean triggerEvent(int id, int type) {
        if (id == LID_EVENT) {
            lid.shouldBeOpen(type > 0);
            return true;
        }

        return super.triggerEvent(id, type);
    }

    /** Client tick: eases the lid toward open or closed (a tenth per tick, as vanilla's chest lid). */
    public void tickLid() {
        lid.tickLid();
    }

    /**
     * How far the lid is open, for the renderer.
     *
     * @param partialTick the frame's partial tick
     * @return 0 (closed) to 1 (open)
     */
    public float lidOpenness(float partialTick) {
        return lid.getOpenness(partialTick);
    }
}
