package com.predator.common.gameplay.entity.projectile;

import com.predator.common.gameplay.item.combistick.SpearItem;
import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * A thrown worshipper spear: flies, hits and sticks like the combi stick; only its entity type (its own model), thrown
 * damage and returned item differ.
 */
public class SpearProjectile extends CombiStickProjectile {

    public SpearProjectile(EntityType<? extends SpearProjectile> entityType, Level level) {
        super(entityType, level);
    }

    public SpearProjectile(SpearItem.Kind kind, Level level, LivingEntity thrower, ItemStack stack) {
        super(typeOf(kind), level, thrower, stack, kind.thrownDamage());
    }

    public static EntityType<SpearProjectile> typeOf(SpearItem.Kind kind) {
        return switch (kind) {
            case VERITANIUM -> PredatorEntityTypes.VERITANIUM_SPEAR.get();
            case XENO -> PredatorEntityTypes.XENO_SPEAR.get();
        };
    }

    /** Only used when the thrown stack is missing (an old save); the stack itself is what normally comes back. */
    @Override
    protected @NotNull ItemStack getDefaultPickupItem() {
        return new ItemStack(
            getType() == PredatorEntityTypes.XENO_SPEAR.get() ? PredatorItems.XENO_SPEAR.get() : PredatorItems.VERITANIUM_SPEAR.get()
        );
    }
}
