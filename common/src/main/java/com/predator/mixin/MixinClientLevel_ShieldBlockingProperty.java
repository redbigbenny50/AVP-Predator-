package com.predator.mixin;

import com.predator.client.PredatorClient;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On joining a world, gives the worshipper shields their {@code blocking} item property if they could not get it at
 * client init (on NeoForge the items are registered later). Does nothing once both have it.
 */
@Mixin(ClientLevel.class)
public class MixinClientLevel_ShieldBlockingProperty {

    @Inject(method = "<init>", at = @At("RETURN"))
    private void avp_predator$registerShieldBlockingProperties(CallbackInfo callbackInfo) {
        PredatorClient.registerShieldBlockingProperties();
    }
}
