package com.predator.common.gameplay.entity.living.yautja.goal;

import com.predator.common.gameplay.cloak.PredatorCloak;
import com.predator.common.gameplay.cloak.PredatorCloakManager;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.registry.init.PredatorGameRules;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Keeps a wild yautja cloaked under the same rules as the player's device. It only decides whether the field should be
 * up; damage, reveals, water and overload are handled by {@link PredatorCloakManager}. It stays down while revealed or
 * while the caster is deployed, and only re-engages after the yautja has been dry for {@code DRY_SETTLE_TICKS}, so a
 * yautja in a river does not loop engage and short out.
 */
public class YautjaCloakGoal extends Goal {

    /** Reveal applied to a cloaked yautja while the cloaking game rule is off, refreshed each tick. */
    private static final int CLOAK_DISABLED_REVEAL_TICKS = 40;

    /** How long after being dry again before it re-engages. Stops it flickering back on the instant it leaves water. */
    private static final int DRY_SETTLE_TICKS = 40;

    private final Yautja yautja;

    private int dryTicks;

    public YautjaCloakGoal(Yautja yautja) {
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
        if (yautja.level().isClientSide) {
            return;
        }

        PredatorCloakManager.tickNonPlayer(yautja);

        // Wet: let the manager's own water handling short the field out, and hold off re-engaging.
        if (yautja.isInWaterOrRain()) {
            dryTicks = 0;
            return;
        }

        if (dryTicks < DRY_SETTLE_TICKS) {
            dryTicks++;
            return;
        }

        // Before the "already cloaked" test, so turning the rule off also uncloaks yautja that are already hidden.
        if (!yautja.level().getGameRules().getBoolean(PredatorGameRules.PREDATOR_CLOAKING)) {
            if (PredatorCloak.isCloaked(yautja)) {
                PredatorCloakManager.revealFor(yautja, CLOAK_DISABLED_REVEAL_TICKS);
            }

            return;
        }

        if (PredatorCloak.isCloaked(yautja) || PredatorCloakManager.isOnCooldown(yautja)) {
            return;
        }

        // Respect deliberate reveal windows (a landed melee blow, a deployed caster) instead of re-cloaking at once.
        if (PredatorCloakManager.isRevealed(yautja)) {
            return;
        }

        // Separate guard: revealFor() does nothing for a yautja that has never cloaked, so isRevealed() can be false
        // while the caster is deployed. It must stay uncloaked to fire.
        if (yautja.isCasterDeployed()) {
            return;
        }

        PredatorCloakManager.engage(yautja);
    }
}
