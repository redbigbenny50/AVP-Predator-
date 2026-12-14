package com.predator.mixin;

import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * {@code GameRules.BooleanValue.create} is package-private in vanilla. avp_predator's own invokers, so its game rules
 * do not lean on BLib's internal mixin package.
 */
@Mixin(GameRules.BooleanValue.class)
public interface MixinGameRulesBooleanValueAccessor {

    @Invoker("create")
    static GameRules.Type<GameRules.BooleanValue> avp_predator$create(boolean defaultValue) {
        throw new AssertionError();
    }
}
