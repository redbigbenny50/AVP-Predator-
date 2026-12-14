package com.predator.common.gameplay.arena.menu;

import com.predator.common.gameplay.arena.ArenaAltarBlockEntity;
import com.predator.common.gameplay.arena.ArenaFights;
import com.predator.common.gameplay.arena.ArenaManager;
import com.predator.common.gameplay.arena.ArenaOpponents;
import com.predator.common.registry.init.PredatorMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * The Arena Altar's fight screen: opponents by mod, rounds, loadout, offering, START, and the owner's EDIT / REWARDS.
 * The server holds every choice; the client shows data slots and sends button presses. The lists go to the client once,
 * in a payload, on the first sync.
 */
public class ArenaAltarMenu extends AbstractContainerMenu {

    public static final int OFFERING_X = 254;

    public static final int OFFERING_Y = 34;

    public static final int DEFAULT_ROUNDS = 5;

    public static final int MAX_ROUNDS = 20;

    /** SET never goes below the rounds honor needs. */
    public static final int MIN_ROUNDS = com.predator.common.gameplay.arena.ArenaFights.MIN_ROUNDS_FOR_HONOR;

    // Buttons. The mod and mob lists have no fixed length (a big pack can list hundreds), so they sit in their own
    // ranges above every fixed button: MOD + index up to MOB, then MOB + index. The button packet carries a full int.
    public static final int MOD = 10_000;

    public static final int MOB = 1_000_000;

    public static final int MODE_DEFAULT = 200;

    public static final int MODE_SET = 201;

    public static final int MODE_ENDLESS = 202;

    public static final int COUNT_DOWN = 203;

    public static final int COUNT_UP = 204;

    public static final int LOADOUT = 300;

    public static final int START = 400;

    public static final int EDIT = 401;

    public static final int REWARDS = 402;

    // Data slots
    public static final int D_MOD = 0;

    public static final int D_MOB = 1;

    public static final int D_MODE = 2;

    public static final int D_COUNT = 3;

    public static final int D_LOADOUT = 4;

    public static final int D_OFFERING = 5;

    public static final int D_FIGHTERS = 6;

    public static final int D_FLAGS = 7;

    public static final int FLAG_EDIT = 1;

    private final BlockPos center;

    private final Player player;

    private final SimpleContainer offering = new SimpleContainer(1) {

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    };

    private final ContainerData data;

    private final List<ArenaOpponents.Group> groups = new ArrayList<>();

    private boolean listsSent;

    private int fighterCheck;

    /** Client side. */
    public ArenaAltarMenu(int id, Inventory inventory) {
        this(id, inventory, BlockPos.ZERO);
    }

    public ArenaAltarMenu(int id, Inventory inventory, BlockPos center) {
        super(PredatorMenuTypes.arenaAltar(), id);
        this.center = center.immutable();
        this.player = inventory.player;
        this.data = new SimpleContainerData(8);
        data.set(D_COUNT, DEFAULT_ROUNDS);
        data.set(D_MOD, 0);
        data.set(D_MOB, 0);
        data.set(D_LOADOUT, 0);
        addDataSlots(data);

        addSlot(new Slot(offering, 0, OFFERING_X, OFFERING_Y) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return multiplierOf(stack) > 0;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        ArenaMenus.addInventory(this, inventory, this::addSlot);

        if (player.level() instanceof ServerLevel level) {
            var manager = ArenaManager.get(level);
            var altar = ArenaMenus.altar(level, center);
            var arena = manager == null || altar == null ? null : manager.byId(altar.arena());

            if (arena != null) {
                groups.addAll(ArenaOpponents.forArena(level, arena));
            }

            if (altar != null && !altar.preset() && (altar.owner() == null || altar.owner().equals(player.getUUID()))) {
                data.set(D_FLAGS, FLAG_EDIT);
            }

            selectFirstAvailable();
        }
    }

    public BlockPos center() {
        return center;
    }

    public ContainerData data() {
        return data;
    }

    /** The offering's multiplier, in halves (iron 2 = x1, gold 3 = x1.5, emerald 4 = x2, diamond 6 = x3); 0 if none. */
    public static int multiplierOf(ItemStack stack) {
        if (stack.is(Items.IRON_INGOT)) {
            return 2;
        }

        if (stack.is(Items.GOLD_INGOT)) {
            return 3;
        }

        if (stack.is(Items.EMERALD)) {
            return 4;
        }

        return stack.is(Items.DIAMOND) ? 6 : 0;
    }

    private void selectFirstAvailable() {
        if (groups.isEmpty()) {
            return;
        }

        var mod = Math.min(data.get(D_MOD), groups.size() - 1);
        data.set(D_MOD, mod);
        var options = groups.get(mod).options();
        var mob = Math.min(data.get(D_MOB), options.size() - 1);

        if (!options.get(mob).available()) {
            mob = 0;

            for (int i = 0; i < options.size(); i++) {
                if (options.get(i).available()) {
                    mob = i;
                    break;
                }
            }
        }

        data.set(D_MOB, mob);
    }

    @Override
    public boolean clickMenuButton(@NotNull Player who, int id) {
        if (!(who instanceof ServerPlayer server)) {
            return true;
        }

        var altar = ArenaMenus.altar(who.level(), center);

        if (altar == null) {
            return false;
        }

        if (id >= MOD && id < MOB && id - MOD < groups.size()) {
            data.set(D_MOD, id - MOD);
            data.set(D_MOB, 0);
            selectFirstAvailable();
        } else if (id >= MOB && !groups.isEmpty()) {
            var options = groups.get(data.get(D_MOD)).options();
            var index = id - MOB;

            if (index < options.size() && options.get(index).available()) {
                data.set(D_MOB, index);
            }
        } else if (id == MODE_DEFAULT || id == MODE_SET || id == MODE_ENDLESS) {
            data.set(D_MODE, id - MODE_DEFAULT);

            if (id == MODE_DEFAULT) {
                data.set(D_COUNT, DEFAULT_ROUNDS);
            }
        } else if (id == COUNT_DOWN || id == COUNT_UP) {
            if (data.get(D_MODE) == 1) {
                data.set(D_COUNT, Math.max(MIN_ROUNDS, Math.min(MAX_ROUNDS, data.get(D_COUNT) + (id == COUNT_UP ? 1 : -1))));
            }
        } else if (id >= LOADOUT && id < LOADOUT + ArenaAltarBlockEntity.MAX_LOADOUTS) {
            if (id - LOADOUT < altar.loadouts().size()) {
                data.set(D_LOADOUT, id - LOADOUT);
            }
        } else if (id == EDIT || id == REWARDS) {
            if (!altar.mayEdit(server)) {
                ArenaMenus.refusedEdit(server);
                return false;
            }

            returnOffering(server);

            if (id == EDIT) {
                ArenaMenus.openLoadouts(server, center);
            } else {
                ArenaMenus.openRewards(server, center);
            }
        } else if (id == START) {
            start(server, altar);
        }

        return true;
    }

    private void start(ServerPlayer server, ArenaAltarBlockEntity altar) {
        if (groups.isEmpty()) {
            return;
        }

        var group = groups.get(data.get(D_MOD));
        var option = group.options().get(data.get(D_MOB));
        var rounds = switch (data.get(D_MODE)) {
            case 1 -> Math.max(MIN_ROUNDS, Math.min(MAX_ROUNDS, data.get(D_COUNT)));
            case 2 -> 0;
            default -> DEFAULT_ROUNDS;
        };
        var request = new ArenaFights.Request(center, group, option, rounds, data.get(D_LOADOUT), multiplierOf(offering.getItem(0)));

        if (ArenaFights.start(server, request)) {
            // The offering is used up only once the fight has really begun.
            offering.setItem(0, ItemStack.EMPTY);
            server.closeContainer();
        }
    }

    @Override
    public void broadcastChanges() {
        if (player instanceof ServerPlayer server) {
            if (!listsSent) {
                listsSent = true;
                ArenaMenuSync.sendAltar(server, this, groups);
            }

            data.set(D_OFFERING, multiplierOf(offering.getItem(0)));

            // Who is inside the border, once a second (a list of players, never an entity search).
            if (--fighterCheck <= 0) {
                fighterCheck = 20;
                data.set(D_FIGHTERS, ArenaFights.countInside(server.serverLevel(), center));
            }
        }

        super.broadcastChanges();
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player who, int index) {
        var slot = slots.get(index);

        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        var stack = slot.getItem();
        var original = stack.copy();

        if (index == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (multiplierOf(stack) > 0 && !slots.get(0).hasItem()) {
            slots.get(0).set(stack.split(1));
        } else {
            return ItemStack.EMPTY;
        }

        slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(@NotNull Player who) {
        return ArenaMenus.nearAltar(who, center);
    }

    @Override
    public void removed(@NotNull Player who) {
        super.removed(who);

        if (who instanceof ServerPlayer server) {
            returnOffering(server);
        }
    }

    /** An offering not used up goes back to its player. */
    private void returnOffering(ServerPlayer server) {
        var stack = offering.removeItemNoUpdate(0);

        if (!stack.isEmpty() && !server.getInventory().add(stack)) {
            server.drop(stack, false);
        }
    }
}
