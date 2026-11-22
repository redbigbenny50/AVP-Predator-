package com.predator.common.gameplay.item.combistick;

import com.predator.common.gameplay.entity.projectile.CombiStickProjectile;
import com.predator.common.gameplay.entity.projectile.SpearProjectile;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 8 - the worshipper warriors' spears. [stated] "another spear weapon same mechanics as the combistick but faster
 * and less damage", with the numbers "9 for veritanium 10 for xeno and 11 for combistick" (tooltip totals, the trident
 * being 9).
 * <ul>
 * <li>Everything a combi stick does - left-click swipe, swipe, stab combo, the right-click charged throw, the poses and
 * swing timing - comes from {@link CombiStickItem}; every mixin tests {@code instanceof CombiStickItem}.</li>
 * <li>A spear is fixed-length: always out, nothing to extend ({@link CombiStickItem#stateOf} answers EXTENDED).</li>
 * <li>Thrown, each spear flies as its own {@link SpearProjectile} and lands as itself.</li>
 * <li>[stated] Warrior drops only: there is no recipe.</li>
 * </ul>
 */
public class SpearItem extends CombiStickItem {

    public enum Kind {

        /** Jungle-plank pole, a jagged scrap of predator veritanium for a head. 9 total, 1.4 swings a second. */
        VERITANIUM("veritanium_spear", 8.0F, -2.6F, 8.0F),

        /** The xenomorph-tail spear from the AVP film. 10 total, 1.2 swings a second. */
        XENO("xeno_spear", 9.0F, -2.8F, 9.0F);

        private final String id;

        private final float attackDamage;

        private final float attackSpeed;

        private final float thrownDamage;

        /**
         * @param attackDamage the damage modifier (the tooltip adds the player's base 1)
         * @param attackSpeed  the speed modifier (attacks a second = 4 + this; the combi stick is -3.0, 1.0 a second)
         * @param thrownDamage thrown damage, one under the melee total, as the combi stick's throw is
         */
        Kind(String id, float attackDamage, float attackSpeed, float thrownDamage) {
            this.id = id;
            this.attackDamage = attackDamage;
            this.attackSpeed = attackSpeed;
            this.thrownDamage = thrownDamage;
        }

        public String id() {
            return id;
        }

        public float thrownDamage() {
            return thrownDamage;
        }
    }

    private final Kind kind;

    public SpearItem(Kind kind) {
        super(kind.attackDamage, kind.attackSpeed);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    /** Nothing to extend or collapse: a spear is always ready (no open sound, no state written to the stack). */
    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean selected) {}

    @Override
    protected CombiStickProjectile createProjectile(Level level, LivingEntity thrower, ItemStack stack) {
        return new SpearProjectile(kind, level, thrower, stack);
    }
}
