package com.predator.common.gameplay.item.combistick;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Holds a combi stick's damage back until the spear is extended. Vanilla deals damage the instant the button is
 * pressed, but the stab's thrust peaks partway through the swing, so the strike is moved to match the animation.
 * Server-side only, from {@code Player.attack} and {@code Player.tick}; the client's predictive attack would
 * double-fire.
 */
public final class CombiStickDelayedStrike {

    /**
     * Must equal AVP_COMBI_SWING_TICKS * AVP_THRUST_END from the render mixins (20 * 0.24 = 4.8, rounded). Move it with
     * them or the hit drifts off the point.
     */
    public static final int STRIKE_DELAY_TICKS = 5;

    /** Must equal AVP_COMBI_SWING_TICKS in MixinLivingEntity_CombiStickSwingDuration. */
    public static final int SWING_TICKS = 20;

    /**
     * A strike is dropped if the target is further than this from the player when it lands, so the delay cannot turn a
     * melee weapon into a ranged one.
     */
    private static final double MAX_STRIKE_RANGE_SQR = 36.0;

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private CombiStickDelayedStrike() {
        throw new UnsupportedOperationException();
    }

    /** {@return true if this attack was deferred and the caller should cancel} */
    public static boolean defer(Player player, Entity target) {
        if (player.level().isClientSide || !CombiStickItem.isExtendedInHand(player)) {
            return false;
        }

        // Riptide's touch hit also comes through Player.attack, has no thrust to wait for, and the spin ends right
        // after it, so it goes straight through.
        if (player.isAutoSpinAttack()) {
            return false;
        }

        // Re-entrancy guard: release() calls Player.attack again, which comes back through here.
        var pending = PENDING.get(player.getUUID());

        if (pending != null && pending.releasing) {
            return false;
        }

        // A new swing replaces a pending one rather than queueing, so one animation never deals damage twice.
        PENDING.put(player.getUUID(), new Pending(target, player.tickCount + STRIKE_DELAY_TICKS));

        return true;
    }

    /** Called every server tick for the player; applies the strike once the thrust has landed. */
    public static void tick(Player player) {
        if (player.level().isClientSide) {
            return;
        }

        var pending = PENDING.get(player.getUUID());

        if (pending == null || pending.releasing) {
            return;
        }

        // A strike due further off than one delay is left over from before a relog (tickCount restarts at 0): drop it.
        if (pending.dueTick - player.tickCount > STRIKE_DELAY_TICKS) {
            PENDING.remove(player.getUUID());
            return;
        }

        if (player.tickCount < pending.dueTick) {
            return;
        }

        PENDING.remove(player.getUUID());

        var target = pending.target;

        // The target may have died, despawned or walked off during the delay.
        if (!target.isAlive() || target.isRemoved()) {
            return;
        }

        if (player.distanceToSqr(target) > MAX_STRIKE_RANGE_SQR) {
            return;
        }

        // Putting the spear away mid-thrust cancels the strike. Same test as defer(), so the worshipper spears (which
        // extend CombiStickItem) land too.
        if (!CombiStickItem.isExtendedInHand(player)) {
            return;
        }

        pending.releasing = true;
        PENDING.put(player.getUUID(), pending);

        player.attack(target);

        PENDING.remove(player.getUUID());
    }

    /** Called on logout so a disconnected player leaves no entry behind. */
    public static void forget(Player player) {
        PENDING.remove(player.getUUID());
    }

    /** Called when the server stops, so no strike or target carries into the next single-player world. */
    public static void clear() {
        PENDING.clear();
    }

    private static final class Pending {

        private final Entity target;

        private final int dueTick;

        private boolean releasing;

        private Pending(Entity target, int dueTick) {
            this.target = target;
            this.dueTick = dueTick;
        }
    }
}
