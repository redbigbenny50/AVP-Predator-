package com.predator.common.gameplay.entity.living.worshipper;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Nov 8 - [stated] fighting a worshipper "outside of the arena (more on that later)" angers the village; inside it does
 * not. Nov 8 - an arena is the border an Arena Altar's totems trace (com.predator.common.gameplay.arena).
 */
public final class WorshipperArena {

    private WorshipperArena() {}

    /**
     * Nov 8 - inside a completed arena's border (the arena altar and totems): fighting there never angers the village.
     */
    public static boolean isArena(Level level, BlockPos pos) {
        var manager = com.predator.common.gameplay.arena.ArenaManager.get(level);
        return manager != null && manager.at(pos) != null;
    }
}
