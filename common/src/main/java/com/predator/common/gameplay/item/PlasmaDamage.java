package com.predator.common.gameplay.item;

import com.predator.common.gameplay.entity.projectile.PlasmaBoltArrowProjectile;
import com.predator.common.gameplay.entity.projectile.PlasmaBoltProjectile;
import com.predator.common.gameplay.entity.projectile.PlasmaShurikenProjectile;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * What counts as a plasma hit: a plasma projectile (caster bolts, plasma bow bolt, plasma shuriken), or a melee blow
 * (attacker is also the direct source) with a plasma sword in the main hand. A new plasma weapon is one line here.
 */
public final class PlasmaDamage {

    private PlasmaDamage() {
        throw new UnsupportedOperationException();
    }

    public static boolean isPlasma(DamageSource source) {
        var direct = source.getDirectEntity();

        if (
            direct instanceof PlasmaBoltProjectile || direct instanceof PlasmaBoltArrowProjectile
                || direct instanceof PlasmaShurikenProjectile
        ) {
            return true;
        }

        var attacker = source.getEntity();

        return attacker != null
            && attacker == direct
            && attacker instanceof LivingEntity living
            && living.getMainHandItem().getItem() instanceof PlasmaSwordItem;
    }
}
