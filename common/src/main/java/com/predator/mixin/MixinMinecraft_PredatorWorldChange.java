package com.predator.mixin;

import com.predator.client.cloak.PredatorSceneColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clears the predator's per-world client state when the world changes or the player leaves, before any packet of the
 * new world is handled. Clearing on the first rendered frame instead wiped cloak and mud states sent on join.
 */
@Mixin(Minecraft.class)
public abstract class MixinMinecraft_PredatorWorldChange {

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void avp_predator$onSetLevel(ClientLevel level, ReceivingLevelScreen.Reason reason, CallbackInfo ci) {
        PredatorSceneColor.onWorldChange(level);
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("HEAD"))
    private void avp_predator$onDisconnect(Screen nextScreen, boolean keepResourcePacks, CallbackInfo ci) {
        PredatorSceneColor.onWorldChange(null);
    }

    /** A server switch (proxy) drops the level without disconnecting. */
    @Inject(method = "clearClientLevel", at = @At("HEAD"))
    private void avp_predator$onClearLevel(Screen nextScreen, CallbackInfo ci) {
        PredatorSceneColor.onWorldChange(null);
    }
}
