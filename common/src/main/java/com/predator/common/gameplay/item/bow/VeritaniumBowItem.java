package com.predator.common.gameplay.item.bow;

import com.predator.common.gameplay.entity.living.yautja.YautjaTier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * A veritanium bow: a normal bow with a {@link #DAMAGE_MULTIPLIER} on arrow damage. Applied in
 * {@code createProjectile}, after vanilla has worked out draw power, crits and Power, so none of that is reimplemented.
 */
public class VeritaniumBowItem extends BowItem {

    /** Arrow damage multiplier. */
    public static double DAMAGE_MULTIPLIER = 1.3D;

    public VeritaniumBowItem() {
        super(new Properties().stacksTo(1).durability(Tiers.DIAMOND.getUses()));
    }

    @Override
    protected @NotNull Projectile createProjectile(
        @NotNull Level level,
        @NotNull LivingEntity shooter,
        @NotNull ItemStack weapon,
        @NotNull ItemStack ammo,
        boolean isCrit
    ) {
        var projectile = super.createProjectile(level, shooter, weapon, ammo, isCrit);

        if (projectile instanceof AbstractArrow arrow) {
            // Multiplied, not set, so vanilla's Power and draw scaling stay. A yautja's tier then scales it like any
            // thrown weapon.
            arrow.setBaseDamage(YautjaTier.scaleThrown(shooter, (float) (arrow.getBaseDamage() * DAMAGE_MULTIPLIER)));
        }

        return projectile;
    }
}
