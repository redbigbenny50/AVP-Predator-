package com.predator.mixin;

import com.predator.client.PredatorClient;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nov 8 - joining a world: the worshipper shields get their {@code blocking} item property now if they could not at
 * client init (on NeoForge the items are not registered until after mods are constructed). Nothing can be blocking
 * before a world exists. Does nothing once both have it.
 */
@Mixin(ClientLevel.class)
public class MixinClientLevel_ShieldBlockingProperty {

    @Inject(method = "<init>", at = @At("RETURN"))
    private void avp_predator$registerShieldBlockingProperties(CallbackInfo callbackInfo) {
        PredatorClient.registerShieldBlockingProperties();
    }
}
