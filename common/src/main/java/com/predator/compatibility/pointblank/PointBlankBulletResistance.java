package com.predator.compatibility.pointblank;

import net.minecraft.world.entity.Entity;

/**
 * Point Blank's side of the gun balancing on yautja; the budget, floor and game rule are shared in
 * {@link com.predator.compatibility.guns.GunDamageParity}. The 0.300 multiplier is copied from avp_alien's
 * {@code PointBlankBulletResistance}: change both together. Point Blank bullets hurt as {@code player_attack}, so
 * {@code MixinHurtingItem_PointBlankHit} marks the target for that call and the yautja's {@code hurt()} asks
 * {@link #isPointBlankHit}; the mark also denies the melee bonus. Launchers and grenades are explosions, never scaled.
 */
public final class PointBlankBulletResistance {

    public static final float DPS_PARITY_MULTIPLIER = 0.300F;

    /** The entity a Point Blank round is landing on right now, on this thread. */
    private static final ThreadLocal<Entity> CURRENT_TARGET = new ThreadLocal<>();

    public static void beginHit(Entity target) {
        CURRENT_TARGET.set(target);
    }

    public static void endHit() {
        CURRENT_TARGET.remove();
    }

    public static boolean isPointBlankHit(Entity target) {
        return target != null && CURRENT_TARGET.get() == target;
    }

    private PointBlankBulletResistance() {}
}
