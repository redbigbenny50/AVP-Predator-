package com.predator.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Nov 7 - [stated] the worshipper workstation GUIs use option B: a village stone brick outer frame and a darkened
 * jungle plank inner panel, so the screens look carved from the village rather than flat. The real block textures are
 * tiled (so resource packs change them too); the plank panel is darkened so the gold and grey text and the gauges stay
 * readable, exactly as in the approved mock.
 */
public final class WorkstationGuiTextures {

    public static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath("avp_predator", "textures/block/village_bricks.png");

    public static final ResourceLocation PANEL = ResourceLocation.withDefaultNamespace("textures/block/jungle_planks.png");

    /** How dark the plank panel is drawn (the mock's 0.38). */
    public static final float PANEL_SHADE = 0.38F;

    /** Frame labels: cream, drawn with the font's own drop shadow so they read on the bricks. */
    public static final int FRAME_LABEL = 0xFFEFE6D2;

    private WorkstationGuiTextures() {}

    /** Tiles a 16x16 block texture over the rectangle [x0,x1) x [y0,y1) in screen pixels, darkened by shade. */
    public static void tile(GuiGraphics g, ResourceLocation texture, int x0, int y0, int x1, int y1, float shade) {
        if (shade != 1.0F) {
            RenderSystem.setShaderColor(shade, shade, shade, 1.0F);
        }

        for (int y = y0; y < y1; y += 16) {
            for (int x = x0; x < x1; x += 16) {
                g.blit(texture, x, y, 0.0F, 0.0F, Math.min(16, x1 - x), Math.min(16, y1 - y), 16, 16);
            }
        }

        if (shade != 1.0F) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
