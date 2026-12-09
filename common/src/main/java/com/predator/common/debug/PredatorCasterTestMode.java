package com.predator.common.debug;

import com.blib.api.common.goap.v1.GOAPUser;
import com.predator.common.gameplay.entity.living.yautja.Yautja;

/**
 * Test mode that pins yautja in place and lets them fire the plasma caster, which is otherwise hard to stage and watch.
 * It disables the GOAP agent (movement and melee) but not the vanilla goals, so the caster runs normally; only
 * {@code shouldDeploy} and the minimum range are suspended.
 */
public final class PredatorCasterTestMode {

    private static boolean enabled;

    private PredatorCasterTestMode() {
        throw new UnsupportedOperationException();
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    /**
     * Freezes or releases a yautja's movement; called from its server tick. Writes only on a change, so it does not
     * fight other code that disables the agent (such as avp_alien's cocoon lock).
     */
    public static void tick(Yautja yautja) {
        if (yautja.level().isClientSide) {
            return;
        }

        var frozen = yautja.isCasterTestFrozen();

        if (enabled == frozen) {
            return;
        }

        var agent = ((GOAPUser<Yautja>) yautja).blib$getGOAPAgentOrNull();

        if (agent == null) {
            return;
        }

        agent.setEnabled(!enabled);
        yautja.setCasterTestFrozen(enabled);

        if (enabled) {
            // Stop dead rather than drifting on whatever momentum the last move action left behind.
            yautja.setDeltaMovement(0.0, yautja.getDeltaMovement().y, 0.0);
        }
    }
}
