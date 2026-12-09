package com.predator.common.gameplay.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * A HUD marker so the wearer can see their cloak is engaged. Carries no behaviour: every cloak rule lives in
 * {@code PredatorCloakManager}. Not vanilla invisibility, which would drop the body geometry the shimmer is drawn on.
 */
public class CloakStatusEffect extends MobEffect {

    public CloakStatusEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x7FB8D4);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return false;
    }
}
