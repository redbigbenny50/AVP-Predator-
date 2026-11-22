package com.predator.client.screen;

import com.predator.common.gameplay.gatherer.GathererStationBlockEntity;
import com.predator.common.gameplay.gatherer.GathererStationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * Option B look (see {@link WorkstationGuiTextures}): stone brick frame, darkened plank panel.
 * <p>
 * The Gatherer Station screen, built to the approved mock (176x182, vanilla font, every position and colour the
 * mock's): the carved-stone panel with DYE and its GRIND bar, the crucible gauge in the liquid's own colour with a tick
 * per bucket, the colour name and MB, EMPTY, and FILL with the bucket in and the dye bucket out.
 */
public class GathererStationScreen extends AbstractContainerScreen<GathererStationMenu> {

    private static final int V_BG = 0xFFC6C6C6;

    private static final int V_HI = 0xFFFFFFFF;

    private static final int V_LO = 0xFF555555;

    private static final int V_EDGE = 0xFF000000;

    private static final int V_LABEL = 0xFF404040;

    private static final int BG = 0xFF2B2826;

    private static final int WELL = 0xFF3D3936;

    private static final int GOLD = 0xFFE8C45C;

    private static final int MUTED = 0xFF9A8F80;

    private static final int FRAME_GREY = 0xFF929597;

    private static final int FRAME_RED = 0xFF7C766F;

    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");

    public GathererStationScreen(GathererStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 182;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("EMPTY"), button -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, GathererStationMenu.BUTTON_EMPTY);
            }
        }).bounds(leftPos + 130, topPos + 44, 34, 14).build());
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        // Outer vanilla panel.
        g.fill(x + 1, y, x + imageWidth - 1, y + imageHeight, V_EDGE);
        g.fill(x, y + 1, x + imageWidth, y + imageHeight - 1, V_EDGE);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, V_BG);
        // Option B: village stone bricks inside the vanilla border.
        WorkstationGuiTextures.tile(g, WorkstationGuiTextures.FRAME, x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 1.0F);
        g.fill(x + 1, y + 1, x + imageWidth - 2, y + 3, V_HI);
        g.fill(x + 1, y + 1, x + 3, y + imageHeight - 2, V_HI);
        g.fill(x + 3, y + imageHeight - 3, x + imageWidth - 1, y + imageHeight - 1, V_LO);
        g.fill(x + imageWidth - 3, y + 3, x + imageWidth - 1, y + imageHeight - 1, V_LO);

        // The carved-stone panel.
        frame(g, 7, 17, 169, 87, FRAME_GREY, BG);
        frame(g, 8, 18, 168, 86, FRAME_RED, BG);
        // ...and a darkened jungle plank panel inside the carved frame.
        WorkstationGuiTextures.tile(g, WorkstationGuiTextures.PANEL, x + 9, y + 19, x + 167, y + 85, WorkstationGuiTextures.PANEL_SHADE);

        // DYE and the mortar's GRIND bar.
        text(g, "DYE", 13, 22, GOLD);
        text(g, "GRIND", 36, 22, MUTED);
        frame(g, 36, 39, 64, 45, MUTED, WELL);
        var grind = 26 * Math.max(0, Math.min(100, menu.grindPercent())) / 100;

        if (grind > 0) {
            g.fill(x + 37, y + 40, x + 37 + grind, y + 44, GOLD);
        }

        // The crucible gauge: the liquid in its own colour, a tick per bucket.
        frame(g, 70, 22, 92, 82, MUTED, WELL);
        var color = menu.color();
        var amount = Math.max(0, Math.min(GathererStationBlockEntity.CAPACITY, menu.amount()));

        if (color != null && amount > 0) {
            var rgb = color.getTextureDiffuseColor() & 0xFFFFFF;
            var top = 81 - 58 * amount / GathererStationBlockEntity.CAPACITY;
            g.fill(x + 71, y + top, x + 91, y + 81, 0xFF000000 | rgb);
            g.fill(x + 71, y + top, x + 91, y + top + 1, 0xFF000000 | lighten(rgb));
        }

        for (int k = 1; k <= 3; k++) {
            var tick = 81 - 58 * k / 4;
            g.fill(x + 70, y + tick, x + 73, y + tick + 1, MUTED);
            g.fill(x + 89, y + tick, x + 92, y + tick + 1, MUTED);
        }

        // Colour name and amount. The longest names (LIGHT BLUE, LIGHT GRAY) end at 154, inside the 168 edge.
        text(g, color == null ? "NONE" : color.getName().replace('_', ' ').toUpperCase(Locale.ROOT), 98, 22, color == null ? MUTED : GOLD);
        text(g, amount + " MB", 98, 32, MUTED);

        text(g, "FILL", 98, 48, MUTED);
        text(g, ">", 120, 67, GOLD);
        g.drawString(font, "Inventory", x + 8, y + 90, WorkstationGuiTextures.FRAME_LABEL, true);

        for (var slot : menu.slots) {
            g.blitSprite(SLOT, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 6, WorkstationGuiTextures.FRAME_LABEL, true);
    }

    private static int lighten(int rgb) {
        int r = (rgb >> 16) & 255;
        int gr = (rgb >> 8) & 255;
        int b = rgb & 255;
        r += (255 - r) * 3 / 10;
        gr += (255 - gr) * 3 / 10;
        b += (255 - b) * 3 / 10;
        return (r << 16) | (gr << 8) | b;
    }

    private void frame(GuiGraphics g, int x0, int y0, int x1, int y1, int border, int fill) {
        g.fill(leftPos + x0, topPos + y0, leftPos + x1, topPos + y1, border);
        g.fill(leftPos + x0 + 1, topPos + y0 + 1, leftPos + x1 - 1, topPos + y1 - 1, fill);
    }

    private void text(GuiGraphics g, String text, int x, int y, int colour) {
        g.drawString(font, text, leftPos + x, topPos + y, colour, false);
    }
}
