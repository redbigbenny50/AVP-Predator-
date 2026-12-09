package com.predator.common.gameplay.effect;

import com.predator.common.registry.init.PredatorMobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.function.ToIntFunction;

/**
 * Side-agnostic view of the mud thermal cloak. {@code entity.hasEffect(...)} is wrong on the client for anything but
 * the local player: vanilla only syncs effects to passengers and the player itself, so an observer's copy of a muddy
 * mob has no effects. Checks go through state the server broadcasts instead. Common code - the client view is injected
 * at client init, like {@code PredatorCloak}.
 */
public final class PredatorMud {

    /** How often the server re-broadcasts remaining duration. Clients interpolate between refreshes. */
    public static final int SYNC_INTERVAL_TICKS = 20;

    /** Duration the overlay treats as "freshly caked"; mud with longer left stays at full thickness. */
    public static final int REFERENCE_DURATION_TICKS = 1200;

    private static volatile ToIntFunction<LivingEntity> clientView = entity -> 0;

    private PredatorMud() {
        throw new UnsupportedOperationException();
    }

    public static void setClientView(ToIntFunction<LivingEntity> view) {
        clientView = view;
    }

    /** {@return remaining mud duration in ticks, or 0 when the entity is not muddy} */
    public static int remainingTicks(@Nullable LivingEntity entity) {
        if (entity == null) {
            return 0;
        }

        if (entity.level().isClientSide) {
            return clientView.applyAsInt(entity);
        }

        var instance = entity.getEffect(PredatorMobEffects.getMudHolder());
        return instance == null ? 0 : instance.getDuration();
    }

    /** {@return {@code true} when this entity is caked in mud and therefore invisible to thermal} */
    public static boolean isMuddy(@Nullable LivingEntity entity) {
        return remainingTicks(entity) > 0;
    }

    /**
     * {@return how thickly the mud reads, 0..1} - full while there is plenty of time left, thinning as it dries and
     * flakes off. Drives the screen overlay's alpha so the wearer can see their own cover wearing out.
     */
    public static float thickness(@Nullable LivingEntity entity, int referenceDuration) {
        var remaining = remainingTicks(entity);

        if (remaining <= 0) {
            return 0.0F;
        }

        var reference = Math.max(1, referenceDuration);
        return Math.min(1.0F, (float) remaining / (float) reference);
    }
}
