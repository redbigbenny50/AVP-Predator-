package com.predator.common.gameplay.effect;

import com.predator.PredatorResources;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * The stun left behind by a yautja's roar: an attribute modifier only (like avp_alien's {@code ImmovableStatusEffect}),
 * so there is no tick handler and it comes off cleanly on expiry, even across a reload. {@code ADD_MULTIPLIED_TOTAL} at
 * -1.0 zeroes movement speed whatever other modifiers apply. Movement only: no blinding or silencing.
 */
public class RoarStunEffect extends MobEffect {

    /** Dull bronze, to read as the mask rather than as a xenomorph effect. */
    private static final int ROAR_BRONZE_COLOR = 0x8C6239;

    public RoarStunEffect() {
        super(MobEffectCategory.HARMFUL, ROAR_BRONZE_COLOR);

        addAttributeModifier(
            Attributes.MOVEMENT_SPEED,
            PredatorResources.location("roar_stun_movement"),
            -1.0,
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        );
    }
}
