package com.predator.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.predator.PredatorResources;
import com.predator.common.gameplay.effect.PredatorMud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The muddy player's own view: a caked vignette that thins as the mud dries and is gone when the effect ends, warning
 * the wearer their thermal cover is running out. Alpha is measured against the longest duration seen for the current
 * application, so a short smear and a full bucket both start opaque; that mark resets when the effect lapses.
 */
public class MudOverlayRenderer {

    private static final ResourceLocation TEXTURE = PredatorResources.location("textures/gui/mud_outline.png");

    private static final int TEXTURE_SIZE = 256;

    /** Mud never renders fainter than this while it is still active. */
    private static final float MINIMUM_ALPHA = 0.15F;

    private static int referenceDuration = PredatorMud.REFERENCE_DURATION_TICKS;

    public static void render(GuiGraphics guiGraphics) {
        var player = Minecraft.getInstance().player;

        if (player == null) {
            return;
        }

        var remaining = PredatorMud.remainingTicks(player);

        if (remaining <= 0) {
            referenceDuration = PredatorMud.REFERENCE_DURATION_TICKS;
            return;
        }

        // Track the high-water mark so a top-up re-thickens the overlay instead of leaving it stuck part-faded.
        if (remaining > referenceDuration) {
            referenceDuration = remaining;
        }

        var alpha = Math.max(MINIMUM_ALPHA, PredatorMud.thickness(player, referenceDuration));

        RenderSystem.enableBlend();
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, alpha);
        guiGraphics.blit(
            TEXTURE,
            0,
            0,
            guiGraphics.guiWidth(),
            guiGraphics.guiHeight(),
            0.0F,
            0.0F,
            TEXTURE_SIZE,
            TEXTURE_SIZE,
            TEXTURE_SIZE,
            TEXTURE_SIZE
        );
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private MudOverlayRenderer() {}
}
