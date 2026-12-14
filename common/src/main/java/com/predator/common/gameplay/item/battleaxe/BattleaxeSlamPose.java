package com.predator.common.gameplay.item.battleaxe;

import com.predator.common.registry.init.PredatorDataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the player's battleaxe is in the slam; both the third-person pose and the first-person view read it. Two
 * weights from 0 to 1, {@code raise} and {@code strike}: in the air, raise climbs over {@link #RAISE_TICKS} and holds;
 * on landing, raise hands over to strike in {@link #STRIKE_TICKS}, holds {@link #HOLD_TICKS}, then eases back over
 * {@link #RETURN_TICKS}. Driven by the leap and landing times the server stamps on the axe, so every client sees it.
 */
public final class BattleaxeSlamPose {

    public static int RAISE_TICKS = 4;

    public static int STRIKE_TICKS = 2;

    public static int HOLD_TICKS = 5;

    public static int RETURN_TICKS = 5;

    /** Never raised longer than this, so a leap that never lands does not freeze the arms up. */
    private static final int MAX_AIRBORNE_TICKS = 60;

    /**
     * Must match {@code BattleaxeItem.MIN_AIRBORNE_TICKS}: ground contact is ignored this long after the leap so the
     * launch tick is not read as a landing.
     */
    private static final int MIN_AIRBORNE_TICKS = 3;

    public static final Pose NONE = new Pose(0.0F, 0.0F);

    public record Pose(
        float raise,
        float strike
    ) {

        public boolean active() {
            return raise > 0.0F || strike > 0.0F;
        }
    }

    private BattleaxeSlamPose() {
        throw new UnsupportedOperationException();
    }

    /**
     * Landings seen on this client, by entity id. The visual chop starts on the first frame a raised player is on the
     * ground, instead of waiting for the server's {@code BATTLEAXE_SLAM_AT} stamp (a ping-long delay). The server still
     * owns the damage, and its stamp is the fallback for anyone who never saw the touchdown.
     */
    private static final Map<Integer, Double> LOCAL_LANDINGS = new ConcurrentHashMap<>();

    /**
     * @param now game time plus the partial tick, for smooth motion between ticks. A double, because a float of the
     *            game time drops the partial tick on old worlds.
     */
    public static Pose of(ItemStack stack, double now) {
        return of(stack, now, null);
    }

    /**
     * @param holder the player being rendered, so the landing can be seen locally instead of waited for. Null falls
     *               back to the server's stamp.
     */
    public static Pose of(ItemStack stack, double now, @Nullable Player holder) {
        var leapAt = stack.get(PredatorDataComponents.BATTLEAXE_LEAP_AT.get());
        var slamAt = stack.get(PredatorDataComponents.BATTLEAXE_SLAM_AT.get());

        if (leapAt != null && (slamAt == null || slamAt < leapAt)) {
            var airborne = (float) (now - leapAt);

            if (airborne < 0.0F || airborne > MAX_AIRBORNE_TICKS) {
                forget(holder);

                return NONE;
            }

            // Was airborne and is now on the ground: this is the first frame to see the touchdown.
            if (holder != null && airborne >= MIN_AIRBORNE_TICKS && holder.onGround()) {
                var landedAt = LOCAL_LANDINGS.computeIfAbsent(holder.getId(), $ -> now);

                return struck((float) (now - landedAt));
            }

            forget(holder);

            return new Pose(Mth.clamp(airborne / RAISE_TICKS, 0.0F, 1.0F), 0.0F);
        }

        // The server's stamp has arrived. Prefer the landing this client saw, so the chop does not restart.
        if (holder != null) {
            var landedAt = LOCAL_LANDINGS.get(holder.getId());

            if (landedAt != null) {
                var since = (float) (now - landedAt);

                if (since >= 0.0F && since < STRIKE_TICKS + HOLD_TICKS + RETURN_TICKS) {
                    return struck(since);
                }

                LOCAL_LANDINGS.remove(holder.getId());
            }
        }

        if (slamAt == null) {
            return NONE;
        }

        var landed = (float) (now - slamAt);

        return landed < 0.0F ? NONE : struck(landed);
    }

    /** The chop, hold and return, measured from the moment of contact - wherever that moment came from. */
    private static Pose struck(float landed) {
        if (landed < STRIKE_TICKS) {
            var k = landed / STRIKE_TICKS;

            return new Pose(1.0F - k, k);
        }

        if (landed < STRIKE_TICKS + HOLD_TICKS) {
            return new Pose(0.0F, 1.0F);
        }

        var easing = (landed - STRIKE_TICKS - HOLD_TICKS) / RETURN_TICKS;

        return easing >= 1.0F ? NONE : new Pose(0.0F, 1.0F - easing);
    }

    private static void forget(@Nullable Player holder) {
        if (holder != null) {
            LOCAL_LANDINGS.remove(holder.getId());
        }
    }

    /** Entity ids are per-session; a stale one would make a stranger's axe chop in the next world. */
    public static void clear() {
        LOCAL_LANDINGS.clear();
    }
}
