package com.predator.common.gameplay.cloak;

import com.predator.common.registry.tag.PredatorEntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/**
 * Side-agnostic entry point for "is this entity's cloak field up?". {@link #isCloaked} is the server-synced bit;
 * {@link #isConcealed} also needs the wearer out of water and rain, which each side works out itself. No client classes
 * here: the client view is injected as a {@link Predicate} (see {@code PredatorCloakClientState}).
 * <p>
 * Not a MobEffect (effects are not sent to observers) and not vanilla invisibility (armour and items still draw).
 */
public final class PredatorCloak {

    /** Cooldown after the field is forced down by damage, or by the wearer switching it off: 60 seconds. */
    public static final int COOLDOWN_TICKS = 1200;

    /** Total damage absorbed while cloaked before the field collapses. 8.0 = four hearts. */
    public static final float DAMAGE_BREAK_THRESHOLD = 8.0F;

    /** How long the field stays down after the wearer lands a melee hit: 2 seconds, then it re-engages for free. */
    public static final int MELEE_REVEAL_TICKS = 40;

    /**
     * How long the field survives continuous water or rain before it overloads: 10 seconds. Shorter exposure only
     * shorts it out visibly, with no cooldown.
     */
    public static final int WATER_TOLERANCE_TICKS = 200;

    /**
     * How long the wearer must stay dry before the soak counter resets (1.5 s), so hopping through a river still
     * counts.
     */
    public static final int WATER_GRACE_TICKS = 30;

    /** How often the "Cloak overloaded" action-bar line is refreshed while the cooldown runs. */
    public static final int OVERLOAD_MESSAGE_INTERVAL_TICKS = 20;

    private static volatile Predicate<LivingEntity> clientView = entity -> false;

    private PredatorCloak() {
        throw new UnsupportedOperationException();
    }

    /** Installed once at client init so common code can ask the client cache without importing it. */
    public static void setClientView(Predicate<LivingEntity> view) {
        clientView = view;
    }

    /**
     * @return {@code true} when the entity's cloak field is engaged. Does NOT account for water — callers that care
     *         about what is actually rendered or targetable want {@link #isConcealed}.
     */
    public static boolean isCloaked(@Nullable LivingEntity entity) {
        if (entity == null) {
            return false;
        }

        return entity.level().isClientSide
            ? clientView.test(entity)
            : PredatorCloakManager.isCloaked(entity);
    }

    /** {@return {@code true} when the entity is cloaked AND the field is not being shorted out by water or rain} */
    public static boolean isConcealed(@Nullable LivingEntity entity) {
        return isCloaked(entity) && !entity.isInWaterOrRain();
    }

    /**
     * {@return {@code true} when the cloak is up but water or rain is arcing across it} The wearer renders normally
     * with the charged-creeper overlay.
     */
    public static boolean isShortingOut(@Nullable LivingEntity entity) {
        return isCloaked(entity) && entity.isInWaterOrRain();
    }

    /**
     * {@return {@code true} when the cloak does not work on {@code observer}} Driven by the
     * {@code avp_predator:cloak_immune} entity-type tag (by default xenomorphs and the warden).
     */
    public static boolean isImmune(@Nullable Entity observer) {
        return observer != null && observer.getType().is(PredatorEntityTypeTags.CLOAK_IMMUNE);
    }
}
