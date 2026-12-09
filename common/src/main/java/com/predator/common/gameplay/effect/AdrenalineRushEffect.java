package com.predator.common.gameplay.effect;

import com.predator.PredatorResources;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * A yautja's adrenaline rush when outnumbered: damage resistance, more melee damage, a little speed and regeneration.
 * The resistance is applied in {@code Yautja.hurt}; the rest lives here. The non-final statics are tuning dials.
 */
public class AdrenalineRushEffect extends MobEffect {

    private static final int ADRENALINE_RED = 0xC81F1F;

    /** Fraction of incoming damage removed while the rush is up. Read by Yautja.hurt. */
    public static float DAMAGE_RESISTANCE = 0.25F;

    /** Melee damage bonus, multiplied into the base. */
    public static double DAMAGE_BONUS = 0.30D;

    /** Health restored per REGEN_INTERVAL_TICKS, per amplifier level: 30 health over 60 s at level I. */
    public static float REGEN_AMOUNT = 1.0F;

    public static int REGEN_INTERVAL_TICKS = 40;

    public AdrenalineRushEffect() {
        super(MobEffectCategory.BENEFICIAL, ADRENALINE_RED);
        addAttributeModifier(
            Attributes.ATTACK_DAMAGE,
            PredatorResources.location("adrenaline_rush_damage"),
            DAMAGE_BONUS,
            AttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );
        addAttributeModifier(
            Attributes.MOVEMENT_SPEED,
            PredatorResources.location("adrenaline_rush_speed"),
            0.10D,
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        );
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.getHealth() < entity.getMaxHealth()) {
            entity.heal(REGEN_AMOUNT * (amplifier + 1));
        }

        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % REGEN_INTERVAL_TICKS == 0;
    }
}
