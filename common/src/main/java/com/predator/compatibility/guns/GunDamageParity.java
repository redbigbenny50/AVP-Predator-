package com.predator.compatibility.guns;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.registry.init.PredatorGameRules;
import com.predator.compatibility.pointblank.PointBlankBulletResistance;
import com.predator.compatibility.tacz.TaczBulletResistance;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Brings third-party guns into line with this suite's own guns against yautja (a port of avp_alien's
 * {@code GunDamageParity}). Each gun mod's damage is scaled (TACZ 0.242, Point Blank 0.300); each yautja then takes at
 * most {@link #DPS_CEILING} per second from all of them together, and past that a hit still deals {@link #FLOOR} of its
 * damage so it visibly lands. Explosions are never scaled. Applied in {@code Yautja.hurt} after dodge and deflect; off
 * with the shared {@code gunBalancing} game rule ({@link PredatorGameRules#GUN_BALANCING}).
 */
public final class GunDamageParity {

    private static final float UNAFFECTED = 1.0F;

    /** Share of a hit's scaled damage that always lands once the budget is spent (between 10 and 15%). */
    public static final float FLOOR = 0.125F;

    /** Most third-party gun dps any one yautja takes: avp_human's best gun, Old Painless, sustains 160. */
    public static final float DPS_CEILING = 160F;

    private static final int WINDOW_TICKS = 20;

    /**
     * Per-yautja rolling windows, weakly held so a dead or unloaded yautja takes its entry with it. Server thread only.
     */
    private static final Map<Yautja, DamageWindow> WINDOWS = new WeakHashMap<>();

    /**
     * {@return the multiplier for an incoming hit}: 1 when it is not third-party gunfire, when it is an explosion, on
     * the client, or with {@code gunBalancing} off.
     */
    public static float damageMultiplier(Yautja target, DamageSource damageSource, float incomingDamage) {
        if (damageSource.is(DamageTypeTags.IS_EXPLOSION) || target.level().isClientSide) {
            return UNAFFECTED;
        }

        // The opt-out, read per hit so /gamerule gunBalancing false applies from the next shot.
        if (!target.level().getGameRules().getBoolean(PredatorGameRules.GUN_BALANCING)) {
            return UNAFFECTED;
        }

        var parity = parityFor(target, damageSource);

        if (parity == UNAFFECTED) {
            return UNAFFECTED;
        }

        return parity * sustainedFireThrottle(target, incomingDamage * parity);
    }

    /** {@return whether this hit is a supported third-party gun's}, for rules that must not treat it as melee. */
    public static boolean isThirdPartyGunfire(Yautja target, DamageSource damageSource) {
        return parityFor(target, damageSource) != UNAFFECTED;
    }

    /**
     * TACZ by its damage-type tag; Point Blank, which uses plain {@code player_attack}, by the hit it is delivering
     * right now (MixinHurtingItem_PointBlankHit).
     */
    private static float parityFor(Yautja target, DamageSource damageSource) {
        if (TaczBulletResistance.isTaczBullet(damageSource)) {
            return TaczBulletResistance.DPS_PARITY_MULTIPLIER;
        }

        if (PointBlankBulletResistance.isPointBlankHit(target)) {
            return PointBlankBulletResistance.DPS_PARITY_MULTIPLIER;
        }

        return UNAFFECTED;
    }

    /** {@return the share of {@code scaledDamage} that lands, in FLOOR..1} */
    private static float sustainedFireThrottle(Yautja target, float scaledDamage) {
        if (scaledDamage <= 0F) {
            // TACZ's second hurt() per bullet carries 0 when the round has no armour-ignore share.
            return 1F;
        }

        var now = target.tickCount;
        var window = WINDOWS.computeIfAbsent(target, $ -> new DamageWindow());

        // A plain started flag: a window starting at Integer.MIN_VALUE overflows the reset test.
        if (!window.started || now - window.startTick >= WINDOW_TICKS || now < window.startTick) {
            window.started = true;
            window.startTick = now;
            window.damage = 0F;
        }

        var remaining = DPS_CEILING * (WINDOW_TICKS / 20F) - window.damage;

        if (remaining <= 0F) {
            return FLOOR;
        }

        window.damage += Math.min(scaledDamage, remaining);

        if (scaledDamage <= remaining) {
            return 1F;
        }

        return Math.max(remaining / scaledDamage, FLOOR);
    }

    private static final class DamageWindow {

        private boolean started;

        private int startTick;

        private float damage;
    }

    private GunDamageParity() {}
}
