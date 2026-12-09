package com.predator.common.gameplay.entity.living.worshipper;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Fighting a worshipper angers the village except inside an arena: the border an Arena Altar's totems trace (see
 * com.predator.common.gameplay.arena).
 */
public final class WorshipperArena {

    private WorshipperArena() {}

    /** Whether the position is inside a completed arena's border, where fighting never angers the village. */
    public static boolean isArena(Level level, BlockPos pos) {
        var manager = com.predator.common.gameplay.arena.ArenaManager.get(level);
        return manager != null && manager.at(pos) != null;
    }
}
