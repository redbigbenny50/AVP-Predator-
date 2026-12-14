package com.predator.mixin;

import com.predator.client.hud.MaskHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Puts the crosshair on the true centre of the screen while the mask HUD shows. Vanilla draws its 15-pixel crosshair at
 * (width - 15) / 2, which on an even GUI width (or height) lands half a GUI pixel left of (or above) the centre; the
 * mask's triangle is centred exactly, so the two did not line up.
 */
@Mixin(Gui.class)
public abstract class MixinGui_MaskHudCrosshair {

    @Unique
    private boolean avp_predator$crosshairShifted;

    @Inject(method = "renderCrosshair", at = @At("HEAD"))
    private void avp_predator$centreCrosshair(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        avp_predator$crosshairShifted = false;

        if (!MaskHud.isShowing(Minecraft.getInstance())) {
            return;
        }

        var dx = guiGraphics.guiWidth() % 2 == 0 ? 0.5F : 0.0F;
        var dy = guiGraphics.guiHeight() % 2 == 0 ? 0.5F : 0.0F;

        if (dx == 0.0F && dy == 0.0F) {
            return;
        }

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(dx, dy, 0.0F);
        avp_predator$crosshairShifted = true;
    }

    @Inject(method = "renderCrosshair", at = @At("RETURN"))
    private void avp_predator$centreCrosshairEnd(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (avp_predator$crosshairShifted) {
            avp_predator$crosshairShifted = false;
            guiGraphics.pose().popPose();
        }
    }
}
