package com.predator.mixin;

import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * {@code GameRules.register} is private in vanilla; PredatorGameRules registers every avp_predator rule through this
 * (avp_alien and BLib carry their own copies, so no mod reaches into another's mixin package).
 */
@Mixin(GameRules.class)
public interface MixinGameRulesAccessor {

    @Invoker("register")
    static <T extends GameRules.Value<T>> GameRules.Key<T> avp_predator$register(
        String name,
        GameRules.Category category,
        GameRules.Type<T> type
    ) {
        throw new AssertionError();
    }
}
