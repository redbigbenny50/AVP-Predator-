package com.predator.mixin;

import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes {@code MobEffectInstance.duration} for writing: there is no public way to shorten a running effect
 * ({@code mapDuration} only reads, and {@code addEffect} ignores a shorter instance). Used only by
 * {@code MudStatusEffect} to drain mud faster in the rain.
 */
@Mixin(MobEffectInstance.class)
public interface MobEffectInstanceDurationAccessor {

    @Accessor("duration")
    void predator$setDuration(int duration);
}
