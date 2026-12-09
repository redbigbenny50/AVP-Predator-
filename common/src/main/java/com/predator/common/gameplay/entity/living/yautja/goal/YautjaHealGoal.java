package com.predator.common.gameplay.entity.living.yautja.goal;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaHealing;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Uses a healing item as soon as YautjaHealing's rules allow. No goal flags and always running, so it never blocks
 * moving or fighting and checks every tick rather than only at start.
 */
public class YautjaHealGoal extends Goal {

    private final Yautja yautja;

    public YautjaHealGoal(Yautja yautja) {
        this.yautja = yautja;
    }

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return true;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (yautja.level() instanceof ServerLevel level && YautjaHealing.wantsToHeal(yautja)) {
            YautjaHealing.useOne(level, yautja);
        }
    }
}
