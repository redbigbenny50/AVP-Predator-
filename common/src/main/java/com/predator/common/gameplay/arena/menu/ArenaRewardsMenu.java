package com.predator.common.gameplay.arena.menu;

import com.predator.common.gameplay.arena.ArenaAltarBlockEntity;
import com.predator.common.registry.init.PredatorMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 8 - the round-reward editor (approved mock: arena_rewards_gui.png): 18 filter-style slots for what each completed
 * round drops. Only weapons, ammo, food, potions, healing items and the pack tag are accepted; blocks and valuables
 * bounce with "Not allowed". SAVE writes the set to the altar.
 */
public class ArenaRewardsMenu extends AbstractContainerMenu {

    public static final int CLEAR = 0;

    public static final int SAVE = 1;

    public static final int DONE = 2;

    private final BlockPos center;

    private final SimpleContainer view = new SimpleContainer(ArenaAltarBlockEntity.REWARD_SLOTS);

    private final NonNullList<ItemStack> working = NonNullList.withSize(ArenaAltarBlockEntity.REWARD_SLOTS, ItemStack.EMPTY);

    public ArenaRewardsMenu(int id, Inventory inventory) {
        this(id, inventory, BlockPos.ZERO);
    }

    public ArenaRewardsMenu(int id, Inventory inventory, BlockPos center) {
        super(PredatorMenuTypes.arenaRewards(), id);
        this.center = center.immutable();

        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new GhostSlot(view, r * 9 + c, 13 + c * 18, 35 + r * 18));
            }
        }

        ArenaMenus.addInventory(this, inventory, this::addSlot);
        var altar = ArenaMenus.altar(inventory.player.level(), center);

        if (altar != null) {
            for (int i = 0; i < working.size(); i++) {
                working.set(i, altar.rewards().get(i).copy());
                view.setItem(i, working.get(i).copy());
            }
        }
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

        switch (id) {
            case CLEAR -> {
                for (int i = 0; i < working.size(); i++) {
                    setSlot(i, ItemStack.EMPTY);
                }
            }
            case SAVE -> {
                for (int i = 0; i < working.size(); i++) {
                    altar.rewards().set(i, working.get(i).copy());
                }

                altar.changed();
                server.displayClientMessage(
                    net.minecraft.network.chat.Component.translatable("message.avp_predator.arena.rewards_saved")
                        .withStyle(net.minecraft.ChatFormatting.GREEN),
                    true
                );
            }
            case DONE -> ArenaMenus.openAltar(server, center);
            default -> {}
        }

        return true;
    }

    @Override
    public void clicked(int slotId, int button, @NotNull ClickType type, @NotNull Player who) {
        if (slotId >= 0 && slotId < ArenaAltarBlockEntity.REWARD_SLOTS) {
            ArenaMenus.ghostClick(this, slots.get(slotId), button, type, who, ArenaMenus::allowedAsReward, this::setSlot);
            return;
        }

        super.clicked(slotId, button, type, who);
    }

    private void setSlot(int index, ItemStack stack) {
        working.set(index, stack.copy());
        view.setItem(index, stack.copy());
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player who, int index) {
        if (index >= ArenaAltarBlockEntity.REWARD_SLOTS) {
            ArenaMenus.ghostQuickMove(
                slots.get(index).getItem(),
                ArenaMenus::allowedAsReward,
                who,
                0,
                ArenaAltarBlockEntity.REWARD_SLOTS,
                i -> working.get(i).isEmpty(),
                this::setSlot
            );
        }

        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(@NotNull Player who) {
        return ArenaMenus.nearAltar(who, center);
    }
}
