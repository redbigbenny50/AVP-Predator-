package com.predator.common.gameplay.block.entity;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * The skinned corpse's inventory, like a corpse mod: always exactly as many whole rows of nine as its contents need, so
 * nothing spills. Up to six rows it opens as vanilla's {@link ChestMenu} (which sorting mods understand); beyond six as
 * {@code CorpseScrollMenu}, whose type the loaders build because {@code MenuType}'s constructor is private in common.
 */
public class SkinnedCorpseBlockEntity extends BaseContainerBlockEntity {

    /** The size an empty corpse starts at, and an old save without a size is read at: five rows. */
    public static final int SIZE = 45;

    private static final String SIZE_TAG = "CorpseSize";

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);

    public SkinnedCorpseBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.SKINNED_CORPSE.get(), pos, state);
    }

    /** Empties the corpse and hands back everything it held, for moving it (a falling corpse). */
    public List<ItemStack> takeAll() {
        var taken = new ArrayList<ItemStack>();

        for (var i = 0; i < items.size(); i++) {
            if (!items.get(i).isEmpty()) {
                taken.add(items.get(i));
                items.set(i, ItemStack.EMPTY);
            }
        }

        setChanged();

        return taken;
    }

    /**
     * Fills the corpse with a victim's belongings, first free slot onward.
     *
     * @return whatever did not fit; the caller drops it so nothing is deleted
     */
    public List<ItemStack> fill(List<ItemStack> stacks) {
        var overflow = new ArrayList<ItemStack>();

        // Grown first, to whole rows, for everything inside plus everything arriving, so the overflow list stays
        // empty; it is kept only as a guard.
        var needed = 0;

        for (var held : items) {
            if (!held.isEmpty()) {
                needed++;
            }
        }

        for (var stack : stacks) {
            if (!stack.isEmpty()) {
                needed++;
            }
        }

        resize(Math.max(9, (needed + 8) / 9 * 9));

        for (var stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }

            var placed = false;

            for (var slot = 0; slot < items.size(); slot++) {
                if (items.get(slot).isEmpty()) {
                    items.set(slot, stack.copy());
                    placed = true;
                    break;
                }
            }

            if (!placed) {
                overflow.add(stack);
            }
        }

        setChanged();

        return overflow;
    }

    /** Resizes to {@code size} slots, packing stacks to the front. Callers must leave room for every stack held. */
    private void resize(int size) {
        if (size == items.size()) {
            return;
        }

        var resized = NonNullList.withSize(size, ItemStack.EMPTY);
        var next = 0;

        for (var held : items) {
            if (!held.isEmpty() && next < size) {
                resized.set(next++, held);
            }
        }

        items = resized;
    }

    @Override
    protected @NotNull Component getDefaultName() {
        return Component.translatable("block.avp_predator.skinned_corpse");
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
    protected @NotNull AbstractContainerMenu createMenu(int containerId, @NotNull Inventory inventory) {
        var rows = items.size() / 9;

        return switch (rows) {
            case 1 -> new ChestMenu(MenuType.GENERIC_9x1, containerId, inventory, this, 1);
            case 2 -> new ChestMenu(MenuType.GENERIC_9x2, containerId, inventory, this, 2);
            case 3 -> new ChestMenu(MenuType.GENERIC_9x3, containerId, inventory, this, 3);
            case 4 -> new ChestMenu(MenuType.GENERIC_9x4, containerId, inventory, this, 4);
            case 5 -> new ChestMenu(MenuType.GENERIC_9x5, containerId, inventory, this, 5);
            case 6 -> new ChestMenu(MenuType.GENERIC_9x6, containerId, inventory, this, 6);
            default -> new com.predator.common.gameplay.menu.CorpseScrollMenu(containerId, inventory, this);
        };
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(SIZE_TAG, items.size());
        com.blib.api.common.inventory.v1.UnreadItems.saveAllItems(tag, items, true, registries, itemsUnread);
    }

    /** Saved entries for items whose mod is not installed: kept and written back, never shown or dropped. */
    private final net.minecraft.nbt.ListTag itemsUnread = new net.minecraft.nbt.ListTag();

    /** Hands over the kept removed-mod entries (cleared here), for a corpse that falls to a new spot. */
    public net.minecraft.nbt.ListTag takeUnread() {
        var taken = itemsUnread.copy();
        itemsUnread.clear();
        setChanged();
        return taken;
    }

    /** Takes kept removed-mod entries from the corpse this one fell from. */
    public void keepUnread(net.minecraft.nbt.ListTag unread) {
        for (var entry : unread) {
            itemsUnread.add(entry.copy());
        }

        setChanged();
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        // A corpse saved before the size was dynamic has no size tag: read it at five rows.
        var size = tag.contains(SIZE_TAG) ? Math.max(9, tag.getInt(SIZE_TAG)) : SIZE;

        items = NonNullList.withSize(size, ItemStack.EMPTY);
        com.blib.api.common.inventory.v1.UnreadItems.loadAllItems(tag, items, registries, itemsUnread);
    }
}
