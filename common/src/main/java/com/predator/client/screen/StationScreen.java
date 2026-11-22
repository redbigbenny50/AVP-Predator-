package com.predator.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 8 - the 176x182 worshipper workstation screens (Metalsmith, Butcher, Spirit Totem, Tracker), drawn exactly like
 * the Gatherer Station: vanilla border, village brick frame, the carved-stone panel (grey frame, red-stone edge) at
 * (7,17)-(169,87) with the darkened plank inside, "Inventory" at (8,90), the slot sprites, the title at (8,6). Each
 * screen draws its own panel contents in {@link #drawPanel}. Text is always the vanilla font at its own size.
 */
public abstract class StationScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {

    protected static final int V_BG = 0xFFC6C6C6;

    protected static final int V_HI = 0xFFFFFFFF;

    protected static final int V_LO = 0xFF555555;

    protected static final int V_EDGE = 0xFF000000;

    protected static final int BG = 0xFF2B2826;

    protected static final int WELL = 0xFF3D3936;

    protected static final int GOLD = 0xFFE8C45C;

    protected static final int MUTED = 0xFF9A8F80;

    protected static final int DIM = 0xFF5A3F2C;

    protected static final int CREAM = 0xFFEFE6D2;

    protected static final int JADE = 0xFF6FBE8E;

    protected static final int WARN = 0xFFE07A4A;

    protected static final int FRAME_GREY = 0xFF929597;

    protected static final int FRAME_RED = 0xFF7C766F;

    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");

    protected StationScreen(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 182;
    }

    /** A vanilla button that sends menu button {@code id}. */
    protected Button button(String label, int id, int x0, int y0, int x1, int y1) {
        return addRenderableWidget(
            Button.builder(Component.literal(label), button -> press(id)).bounds(leftPos + x0, topPos + y0, x1 - x0, y1 - y0).build()
        );
    }

    protected void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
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
        g.fill(x + 1, y, x + imageWidth - 1, y + imageHeight, V_EDGE);
        g.fill(x, y + 1, x + imageWidth, y + imageHeight - 1, V_EDGE);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, V_BG);
        WorkstationGuiTextures.tile(g, WorkstationGuiTextures.FRAME, x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 1.0F);
        g.fill(x + 1, y + 1, x + imageWidth - 2, y + 3, V_HI);
        g.fill(x + 1, y + 1, x + 3, y + imageHeight - 2, V_HI);
        g.fill(x + 3, y + imageHeight - 3, x + imageWidth - 1, y + imageHeight - 1, V_LO);
        g.fill(x + imageWidth - 3, y + 3, x + imageWidth - 1, y + imageHeight - 1, V_LO);
        frame(g, 7, 17, 169, 87, FRAME_GREY, BG);
        frame(g, 8, 18, 168, 86, FRAME_RED, BG);
        WorkstationGuiTextures.tile(g, WorkstationGuiTextures.PANEL, x + 9, y + 19, x + 167, y + 85, WorkstationGuiTextures.PANEL_SHADE);
        g.drawString(font, "Inventory", x + 8, y + 90, WorkstationGuiTextures.FRAME_LABEL, true);

        for (var slot : menu.slots) {
            g.blitSprite(SLOT, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }

        drawPanel(g, mouseX - x, mouseY - y);
    }

    /** The panel's own contents, in screen-relative pixels (the mock's coordinates). */
    protected abstract void drawPanel(GuiGraphics g, int mouseX, int mouseY);

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 6, WorkstationGuiTextures.FRAME_LABEL, true);
    }

    protected void frame(GuiGraphics g, int x0, int y0, int x1, int y1, int border, int fill) {
        g.fill(leftPos + x0, topPos + y0, leftPos + x1, topPos + y1, border);
        g.fill(leftPos + x0 + 1, topPos + y0 + 1, leftPos + x1 - 1, topPos + y1 - 1, fill);
    }

    protected void text(GuiGraphics g, String text, int x, int y, int colour) {
        g.drawString(font, text, leftPos + x, topPos + y, colour, false);
    }

    protected void textRight(GuiGraphics g, String text, int right, int y, int colour) {
        g.drawString(font, text, leftPos + right - font.width(text), topPos + y, colour, false);
    }

    /** The mock's arrow: a muted shaft from x0 to x1 at y, with its head. */
    protected void arrow(GuiGraphics g, int x0, int x1, int y) {
        g.fill(leftPos + x0, topPos + y, leftPos + x1 - 3, topPos + y + 1, MUTED);

        for (int k = 0; k < 4; k++) {
            g.fill(leftPos + x1 - 4 + k, topPos + y - 3 + k, leftPos + x1 - 3 + k, topPos + y + 4 - k, MUTED);
        }
    }
}
