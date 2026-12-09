package com.predator.common.gameplay.entity.projectile;

import com.predator.common.gameplay.entity.living.yautja.YautjaTier;
import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * The wrist-bracer dart: an {@code AbstractArrow} (velocity-scaled damage, sticking, pickup rules) with a flatter path.
 * The range comes from gravity, not speed: a third of an arrow's pull gives roughly three times the flat distance,
 * while more speed would also mean more damage.
 */
public class VeritaniumDartProjectile extends AbstractArrow {

    /** A third of vanilla's arrow gravity (0.05). */
    private static final double DART_GRAVITY = 0.0167;

    /** Base damage before the velocity scaling {@code AbstractArrow} applies. Below an arrow's 2.0: it is a dart. */
    private static final double BASE_DAMAGE = 1.5;

    public VeritaniumDartProjectile(EntityType<? extends VeritaniumDartProjectile> entityType, Level level) {
        super(entityType, level);
        setBaseDamage(BASE_DAMAGE);
    }

    public VeritaniumDartProjectile(Level level, LivingEntity shooter) {
        super(PredatorEntityTypes.VERITANIUM_DART.get(), shooter, level, new ItemStack(PredatorItems.VERITANIUM_DART.get()), null);

        // Tech, not thrown: the wrist launcher supplies the force (YautjaTier.techDamage). A player's dart is
        // unchanged.
        setBaseDamage(YautjaTier.scaleTech(shooter, (float) BASE_DAMAGE));
    }

    @Override
    protected double getDefaultGravity() {
        return DART_GRAVITY;
    }

    @Override
    protected @NotNull ItemStack getDefaultPickupItem() {
        return new ItemStack(PredatorItems.VERITANIUM_DART.get());
    }

    /** Vanilla's arrow hit sound as a placeholder, alongside the placeholder texture. Swap both together. */
    @Override
    protected @NotNull SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.ARROW_HIT;
    }
}
