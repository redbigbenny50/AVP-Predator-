package com.predator.mixin;

import com.predator.client.shouldercaster.ShoulderCasterReticle;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nov 18 - the shoulder caster's first-person reticle, over the rest of the HUD. See ShoulderCasterReticle.
 */
@Mixin(Gui.class)
public abstract class MixinGui_ShoulderCasterReticle {

    @Inject(method = "render", at = @At("RETURN"))
    private void avp_predator$shoulderCasterReticle(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        ShoulderCasterReticle.render(guiGraphics, deltaTracker);
    }
}
