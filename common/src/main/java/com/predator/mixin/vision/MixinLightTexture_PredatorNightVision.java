package com.predator.mixin.vision;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.predator.client.vision.PredatorNightVision;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mask night vision: the light map reads the player as having night vision, exactly as the potion does. The strength
 * comes from {@link MixinGameRenderer_PredatorNightVision}.
 */
@Mixin(LightTexture.class)
public abstract class MixinLightTexture_PredatorNightVision {

    @WrapOperation(
        method = "updateLightTexture",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;hasEffect(Lnet/minecraft/core/Holder;)Z"
        )
    )
    private boolean avp_predator$maskNightVision(
        LocalPlayer player,
        Holder<MobEffect> effect,
        Operation<Boolean> original
    ) {
        if (effect == MobEffects.NIGHT_VISION && PredatorNightVision.appliesTo(player)) {
            return true;
        }
        return original.call(player, effect);
    }
}
