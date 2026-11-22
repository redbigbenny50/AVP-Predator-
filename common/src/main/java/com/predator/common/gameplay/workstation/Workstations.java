package com.predator.common.gameplay.workstation;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Nov 8 - the screens of the job-site pieces built as Wright pieces (one block per piece, possibly several parts): the
 * Butcher Block, the Spirit Totem and the Tracker Table. The menus are opened at the piece's ORIGIN block, which is
 * what their reach and still-there checks use.
 */
public final class Workstations {

    private Workstations() {}

    /** {@return the screen for the piece {@code id} at {@code origin}, or null when the piece has none} */
    public static @Nullable MenuProvider menu(String id, Level level, BlockPos origin) {
        var access = ContainerLevelAccess.create(level, origin);

        return switch (id) {
            case "butcher_block" -> provider(
                "block.avp_predator.butcher_block",
                (containerId, inventory, player) -> new ButcherMenu(containerId, inventory, access)
            );
            case "spirit_totem" -> provider(
                "block.avp_predator.spirit_totem",
                (containerId, inventory, player) -> new SpiritTotemMenu(containerId, inventory, access)
            );
            case "tracker_table" -> provider(
                "block.avp_predator.tracker_table",
                (containerId, inventory, player) -> new TrackerMenu(containerId, inventory, access)
            );
            default -> null;
        };
    }

    private static MenuProvider provider(String title, net.minecraft.world.inventory.MenuConstructor constructor) {
        return new SimpleMenuProvider(constructor, Component.translatable(title));
    }
}
