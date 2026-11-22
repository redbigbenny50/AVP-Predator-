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
 * Nov 21 - while the predator mask's HUD shows, the boss bars move down under its compass, as in his concept - vanilla
 * draws them at the very top, right over it. Everything the overlay draws is shifted, on both loaders.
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
