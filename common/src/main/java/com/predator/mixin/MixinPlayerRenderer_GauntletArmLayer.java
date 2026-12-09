package com.predator.mixin;

import com.predator.client.render.layer.GauntletArmLayer;
import com.predator.client.shouldercaster.ShoulderCasterLayer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds {@link GauntletArmLayer} and {@link ShoulderCasterLayer} (the shoulder caster on the back) to every player
 * renderer. Extends LivingEntityRenderer rather than shadowing {@code addLayer}, since @Shadow cannot reach an
 * inherited method; the constructor only satisfies javac.
 */
@Mixin(PlayerRenderer.class)
public abstract class MixinPlayerRenderer_GauntletArmLayer extends LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private MixinPlayerRenderer_GauntletArmLayer(
        EntityRendererProvider.Context context,
        PlayerModel<AbstractClientPlayer> model,
        float shadowRadius
    ) {
        super(context, model, shadowRadius);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void avp_predator$addGauntletArmLayer(
        EntityRendererProvider.Context context,
        boolean slim,
        CallbackInfo callback
    ) {
        this.addLayer(new GauntletArmLayer(this));
        this.addLayer(new ShoulderCasterLayer(this));
    }
}
