package com.predator.common.gameplay.entity.living.yautja.goal;

import net.minecraft.world.entity.ai.goal.Goal;

import java.util.function.BooleanSupplier;

/**
 * Runs another goal only while a condition holds, and stops it the moment the condition fails. Used for the Hunter's
 * bare-handed fight: the weapon goals decide everything inside {@code tick()}, so one wrapper gates them all without
 * touching each goal.
 */
public final class YautjaGatedGoal extends Goal implements com.blib.api.common.perf.v1.BLibPerf.Named {

    private final Goal inner;

    private final BooleanSupplier allowed;

    private final Runnable onClosed;

    /** /blib perf reports the gate under the goal it guards, not as one lump "YautjaGatedGoal". */
    private final String perfName;

    public YautjaGatedGoal(Goal inner, BooleanSupplier allowed) {
        this(inner, allowed, () -> {});
    }

    /**
     * {@code onClosed} puts away whatever the inner goal left out (a deployed caster, a drawn bow, a hook in flight):
     * the weapon goals keep that state on the yautja and do not clear it themselves.
     */
    public YautjaGatedGoal(Goal inner, BooleanSupplier allowed, Runnable onClosed) {
        this.inner = inner;
        this.allowed = allowed;
        this.onClosed = onClosed;
        setFlags(inner.getFlags());

        var innerName = inner.getClass().getName();
        this.perfName = "Gated " + innerName.substring(innerName.lastIndexOf('.') + 1);
    }

    @Override
    public String perfName() {
        return perfName;
    }

    @Override
    public boolean canUse() {
        return allowed.getAsBoolean() && inner.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return allowed.getAsBoolean() && inner.canContinueToUse();
    }

    @Override
    public boolean isInterruptable() {
        return inner.isInterruptable();
    }

    @Override
    public void start() {
        inner.start();
    }

    @Override
    public void stop() {
        inner.stop();

        if (!allowed.getAsBoolean()) {
            onClosed.run();
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return inner.requiresUpdateEveryTick();
    }

    @Override
    public void tick() {
        inner.tick();
    }

    @Override
    public String toString() {
        return "Gated[" + inner + "]";
    }
}
