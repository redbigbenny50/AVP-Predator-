package com.predator.common.gameplay.arena.menu;

import com.predator.common.gameplay.arena.ArenaAltarBlockEntity;
import com.predator.common.gameplay.arena.ArenaLoadout;
import com.predator.common.registry.init.PredatorMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * The loadout editor: the owner's working copy of one loadout - its 32 filter-style slots (4 armour, offhand, 9 hotbar,
 * 18 pack), its name and infinite-ammo flag. SAVE writes the copy to the altar; picking another loadout or NEW starts a
 * fresh copy. Items clicked in are never taken.
 */
public class ArenaLoadoutMenu extends AbstractContainerMenu {

    public static final int SELECT = 0;

    public static final int NEW = 100;

    public static final int SAVE = 101;

    public static final int DELETE = 102;

    public static final int DONE = 103;

    public static final int AMMO = 104;

    public static final int D_SELECTED = 0;

    public static final int D_AMMO = 1;

    public static final int D_COUNT = 2;

    public static final int D_DIRTY = 3;

    private final BlockPos center;

    private final Player player;

    private final SimpleContainer view = new SimpleContainer(ArenaLoadout.SIZE);

    private final ContainerData data = new SimpleContainerData(4);

    private ArenaLoadout working = new ArenaLoadout(BLANK_NAME);

    private String name = "Loadout";

    private boolean sync = true;

    public ArenaLoadoutMenu(int id, Inventory inventory) {
        this(id, inventory, BlockPos.ZERO);
    }

    public ArenaLoadoutMenu(int id, Inventory inventory, BlockPos center) {
        super(PredatorMenuTypes.arenaLoadout(), id);
        this.center = center.immutable();
        this.player = inventory.player;
        addDataSlots(data);
        data.set(D_SELECTED, -1);

        // Armour (head to feet) down the left, the offhand under it, then the hotbar row and two pack rows.
        for (int i = 0; i < 4; i++) {
            addSlot(new GhostSlot(view, ArenaLoadout.ARMOR + i, 113, 47 + i * 18));
        }

        addSlot(new GhostSlot(view, ArenaLoadout.OFFHAND, 113, 125));

        for (int c = 0; c < 9; c++) {
            addSlot(new GhostSlot(view, ArenaLoadout.HOTBAR + c, 137 + c * 18, 47));
        }

        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new GhostSlot(view, ArenaLoadout.PACK + r * 9 + c, 137 + c * 18, 77 + r * 18));
            }
        }

        ArenaMenus.addInventory(this, inventory, this::addSlot);

        var altar = ArenaMenus.altar(player.level(), center);

        if (altar != null && !altar.loadouts().isEmpty()) {
            load(altar, 0);
        }
    }

    public ContainerData data() {
        return data;
    }

    /** The name of the blank loadout shown when the altar has none saved. */
    public static final String BLANK_NAME = "Loadout";

    private void load(ArenaAltarBlockEntity altar, int index) {
        var source = altar.loadout(index);

        if (source == null) {
            return;
        }

        working = ArenaLoadout.load(source.save(player.level().registryAccess()), player.level().registryAccess());
        name = working.name();
        data.set(D_SELECTED, index);
        data.set(D_AMMO, working.infiniteAmmo() ? 1 : 0);
        data.set(D_DIRTY, 0);
        refreshView();
    }

    private void refreshView() {
        for (int i = 0; i < ArenaLoadout.SIZE; i++) {
            view.setItem(i, working.slots().get(i).copy());
        }
    }

    /** From the name field (C2S payload). */
    public void rename(String newName) {
        var cleaned = ArenaLoadout.clean(newName);

        // The screen echoes the saved name back when a loadout is picked; that is not an edit.
        if (cleaned.equals(name)) {
            return;
        }

        name = cleaned;
        working.setName(name);
        data.set(D_DIRTY, 1);
    }

    public String name() {
        return name;
    }

    @Override
    public boolean clickMenuButton(@NotNull Player who, int id) {
        if (!(who instanceof ServerPlayer server)) {
            return true;
        }

        var altar = ArenaMenus.altar(who.level(), center);

        if (altar == null || !altar.mayEdit(server)) {
            ArenaMenus.refusedEdit(server);
            return false;
        }

        if (id >= SELECT && id < SELECT + ArenaAltarBlockEntity.MAX_LOADOUTS) {
            load(altar, id - SELECT);
        } else if (id == NEW) {
            if (altar.loadouts().size() >= ArenaAltarBlockEntity.MAX_LOADOUTS) {
                server.displayClientMessage(
                    net.minecraft.network.chat.Component.translatable(
                        "message.avp_predator.arena.loadouts_full",
                        ArenaAltarBlockEntity.MAX_LOADOUTS
                    ).withStyle(net.minecraft.ChatFormatting.RED),
                    true
                );
                return true;
            }

            working = new ArenaLoadout("Loadout " + (altar.loadouts().size() + 1));
            name = working.name();
            altar.loadouts().add(ArenaLoadout.load(working.save(server.registryAccess()), server.registryAccess()));
            altar.changed();
            data.set(D_SELECTED, altar.loadouts().size() - 1);
            data.set(D_AMMO, 0);
            data.set(D_DIRTY, 0);
            refreshView();
            sync = true;
        } else if (id == SAVE) {
            var index = data.get(D_SELECTED);

            if (index < 0 || index >= altar.loadouts().size()) {
                if (altar.loadouts().size() >= ArenaAltarBlockEntity.MAX_LOADOUTS) {
                    return true;
                }

                altar.loadouts().add(ArenaLoadout.load(working.save(server.registryAccess()), server.registryAccess()));
                data.set(D_SELECTED, altar.loadouts().size() - 1);
            } else {
                altar.loadouts().set(index, ArenaLoadout.load(working.save(server.registryAccess()), server.registryAccess()));
            }

            altar.changed();
            data.set(D_DIRTY, 0);
            sync = true;
        } else if (id == DELETE) {
            var index = data.get(D_SELECTED);

            if (index >= 0 && index < altar.loadouts().size()) {
                altar.loadouts().remove(index);
                altar.changed();
            }

            if (altar.loadouts().isEmpty()) {
                // A fresh blank loadout: nothing unsaved, so a later SAVE prompt can't bring the deleted one back.
                working = new ArenaLoadout(BLANK_NAME);
                name = working.name();
                data.set(D_SELECTED, -1);
                data.set(D_AMMO, 0);
                data.set(D_DIRTY, 0);
                refreshView();
            } else {
                load(altar, Math.min(index, altar.loadouts().size() - 1));
            }

            sync = true;
        } else if (id == AMMO) {
            working.setInfiniteAmmo(!working.infiniteAmmo());
            data.set(D_AMMO, working.infiniteAmmo() ? 1 : 0);
            data.set(D_DIRTY, 1);
        } else if (id == DONE) {
            ArenaMenus.openAltar(server, center);
        }

        return true;
    }

    @Override
    public void clicked(int slotId, int button, @NotNull ClickType type, @NotNull Player who) {
        if (slotId >= 0 && slotId < ArenaLoadout.SIZE) {
            ArenaMenus.ghostClick(this, slots.get(slotId), button, type, who, ArenaMenus::allowedInLoadout, this::setSlot);
            return;
        }

        super.clicked(slotId, button, type, who);
    }

    private void setSlot(int index, ItemStack stack) {
        working.slots().set(index, stack.copy());
        view.setItem(index, stack.copy());
        data.set(D_DIRTY, 1);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player who, int index) {
        if (index >= ArenaLoadout.SIZE) {
            ArenaMenus.ghostQuickMove(
                slots.get(index).getItem(),
                ArenaMenus::allowedInLoadout,
                who,
                ArenaLoadout.HOTBAR,
                ArenaLoadout.SIZE,
                i -> working.slots().get(i).isEmpty(),
                this::setSlot
            );
        }

        // The real stack never moves: a ghost slot only records a copy.
        return ItemStack.EMPTY;
    }

    @Override
    public void broadcastChanges() {
        if (sync && player instanceof ServerPlayer server) {
            sync = false;
            ArenaMenuSync.sendLoadouts(server, this, ArenaMenus.altar(server.level(), center));
        }

        data.set(D_COUNT, countLoadouts());
        super.broadcastChanges();
    }

    private int countLoadouts() {
        var altar = ArenaMenus.altar(player.level(), center);
        return altar == null ? 0 : altar.loadouts().size();
    }

    @Override
    public boolean stillValid(@NotNull Player who) {
        return ArenaMenus.nearAltar(who, center);
    }
}
