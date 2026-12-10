package com.predator.mixin.vision;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.predator.client.vision.PredatorNightVision;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Mask night vision: the fog and sky colour brighten as they do under the potion, so the horizon matches the world. */
@Mixin(FogRenderer.class)
public abstract class MixinFogRenderer_PredatorNightVision {

    @WrapOperation(
        method = "setupColor",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;hasEffect(Lnet/minecraft/core/Holder;)Z"
        )
    )
    private static boolean avp_predator$maskNightVision(
        LivingEntity entity,
        Holder<MobEffect> effect,
        Operation<Boolean> original
    ) {
        if (effect == MobEffects.NIGHT_VISION && PredatorNightVision.appliesTo(entity)) {
            return true;
        }
        return original.call(entity, effect);
    }
}
