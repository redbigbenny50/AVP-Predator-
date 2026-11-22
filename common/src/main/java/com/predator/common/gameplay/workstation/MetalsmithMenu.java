package com.predator.common.gameplay.workstation;

import com.predator.common.gameplay.workstation.sharpen.Sharpening;
import com.predator.common.gameplay.wright.WrightBlocks;
import com.predator.common.registry.init.PredatorMenuTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 8 - the Metalsmith Table: sharpening. Every position is the approved mock's (176x182).
 * <ul>
 * <li>WEAPON (14,33): any melee weapon ({@link Sharpening#isWeapon}).</li>
 * <li>EDGE (14,64): flint, an iron ingot, a diamond or a veritanium shard.</li>
 * <li>HONE moves the weapon into the output (68,48) with a fresh edge and uses one edge material. It does nothing while
 * the output still holds the last weapon.</li>
 * </ul>
 */
public class MetalsmithMenu extends StationMenu {

    public static final int WEAPON = 0;

    public static final int EDGE = 1;

    public static final int OUTPUT = 2;

    public static final int BUTTON_HONE = 0;

    public MetalsmithMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, ContainerLevelAccess.NULL);
    }

    public MetalsmithMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
        super(PredatorMenuTypes.metalsmithTable(), containerId, inventory, access, 3, WrightBlocks.METALSMITH_TABLE.get());
        addSlot(new Slot(station, WEAPON, 14, 33) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return Sharpening.isWeapon(stack);
            }
        });
        addSlot(new Slot(station, EDGE, 14, 64) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return Sharpening.Edge.of(stack) != null;
            }
        });
        addSlot(new Slot(station, OUTPUT, 68, 48) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }
        });
        addInventory(inventory);
    }

    public ItemStack weapon() {
        return getSlot(WEAPON).getItem();
    }

    public ItemStack edgeMaterial() {
        return getSlot(EDGE).getItem();
    }

    public ItemStack output() {
        return getSlot(OUTPUT).getItem();
    }

    /** {@return whether HONE would do something right now} */
    public boolean canHone() {
        return Sharpening.isWeapon(weapon()) && Sharpening.Edge.of(edgeMaterial()) != null && output().isEmpty();
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        if (id != BUTTON_HONE || !canHone()) {
            return false;
        }

        var edge = Sharpening.Edge.of(edgeMaterial());
        var weapon = station.removeItem(WEAPON, 1);
        station.removeItem(EDGE, 1);
        station.setItem(OUTPUT, Sharpening.hone(weapon, edge));
        access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 1.0F));
        broadcastChanges();
        return true;
    }
}
