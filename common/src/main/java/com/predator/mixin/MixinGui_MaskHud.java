package com.predator.mixin;

import com.predator.client.hud.MaskHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nov 21 - the predator mask's HUD frame, drawn FIRST in the HUD so everything else - hotbar, hearts, crosshair, boss
 * bars, other mods' HUD - draws over it. The same on both loaders: NeoForge's Gui.render keeps vanilla's signature and
 * runs its layers inside it. See MaskHud.
 */
@Mixin(Gui.class)
public abstract class MixinGui_MaskHud {

    @Inject(method = "render", at = @At("HEAD"))
    private void avp_predator$maskHud(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        MaskHud.render(guiGraphics, deltaTracker);
    }
}
