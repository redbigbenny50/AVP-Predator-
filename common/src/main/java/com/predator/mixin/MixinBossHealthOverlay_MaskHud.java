package com.predator.mixin;

import com.predator.client.hud.MaskHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While the predator mask's HUD shows, boss bars are shifted down under its compass instead of drawing over it at the
 * top of the screen.
 */
@Mixin(BossHealthOverlay.class)
public abstract class MixinBossHealthOverlay_MaskHud {

    @Unique
    private boolean avp_predator$pushed;

    @Inject(method = "render", at = @At("HEAD"))
    private void avp_predator$pushUnderCompass(GuiGraphics guiGraphics, CallbackInfo ci) {
        var push = MaskHud.bossBarPush(Minecraft.getInstance());
        avp_predator$pushed = push > 0;

        if (avp_predator$pushed) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0.0F, push, 0.0F);
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void avp_predator$popPush(GuiGraphics guiGraphics, CallbackInfo ci) {
        if (avp_predator$pushed) {
            guiGraphics.pose().popPose();
            avp_predator$pushed = false;
        }
    }
}
