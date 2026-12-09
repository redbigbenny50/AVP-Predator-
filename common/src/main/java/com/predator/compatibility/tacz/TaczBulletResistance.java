package com.predator.compatibility.tacz;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;

/**
 * TACZ's side of gun balancing on yautja, using the same numbers avp_alien uses on xenomorphs (shared budget, floor and
 * game rule in {@link com.predator.compatibility.guns.GunDamageParity}). The 0.242 multiplier is avp_human's median dps
 * over TACZ's and is copied from avp_alien's {@code TaczBulletResistance}: change both or neither. Bullets are found by
 * the {@code tacz:bullets} damage-type tag, by id, so TACZ is not a dependency.
 */
public final class TaczBulletResistance {

    private static final TagKey<DamageType> TACZ_BULLETS =
        TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("tacz", "bullets"));

    public static final float DPS_PARITY_MULTIPLIER = 0.242F;

    public static boolean isTaczBullet(DamageSource damageSource) {
        return damageSource.is(TACZ_BULLETS);
    }

    private TaczBulletResistance() {}
}
