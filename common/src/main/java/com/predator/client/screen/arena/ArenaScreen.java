package com.predator.client.screen.arena;

import com.predator.client.screen.WorkstationGuiTextures;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Nov 8 - the arena screens' shared frame: 320 x 248, village-brick outer frame, dark-plank panel at (7,17)-(313,151),
 * the player inventory below - drawn exactly as the approved mocks and the other workstation screens. Also the mocks'
 * selectable rows (gold when chosen) and their slim scroll bars.
 */
public abstract class ArenaScreen<M extends AbstractContainerMenu> extends com.predator.client.screen.FitContainerScreen<M> {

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

    protected ArenaScreen(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 320;
        imageHeight = 248;
        inventoryLabelX = 79;
        inventoryLabelY = 154;
    }

    protected Button button(String label, int id, int x0, int y0, int x1, int y1) {
        return addRenderableWidget(
            Button.builder(Component.literal(label), b -> press(id)).bounds(leftPos + x0, topPos + y0, x1 - x0, y1 - y0).build()
        );
    }

    protected void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void renderFitted(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderFitted(graphics, mouseX, mouseY, partialTick);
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
        frame(g, 7, 17, 313, 151, FRAME_GREY, BG);
        frame(g, 8, 18, 312, 150, FRAME_RED, BG);
        WorkstationGuiTextures.tile(g, WorkstationGuiTextures.PANEL, x + 9, y + 19, x + 311, y + 149, WorkstationGuiTextures.PANEL_SHADE);

        for (var slot : menu.slots) {
            g.blitSprite(SLOT, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }

        drawPanel(g, mouseX - x, mouseY - y);
    }

    protected abstract void drawPanel(GuiGraphics g, int mouseX, int mouseY);

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 6, WorkstationGuiTextures.FRAME_LABEL, true);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, WorkstationGuiTextures.FRAME_LABEL, true);
    }

    protected void frame(GuiGraphics g, int x0, int y0, int x1, int y1, int border, int fill) {
        g.fill(leftPos + x0, topPos + y0, leftPos + x1, topPos + y1, border);
        g.fill(leftPos + x0 + 1, topPos + y0 + 1, leftPos + x1 - 1, topPos + y1 - 1, fill);
    }

    protected void text(GuiGraphics g, String text, int x, int y, int colour) {
        g.drawString(font, text, leftPos + x, topPos + y, colour, false);
    }

    /** A mock row: 12 tall, gold frame and dark-brown fill when chosen. The label is trimmed to fit its frame. */
    protected void row(GuiGraphics g, String label, int x0, int y0, int x1, boolean selected, boolean enabled) {
        frame(g, x0, y0, x1, y0 + 12, selected ? GOLD : MUTED, selected ? DIM : WELL);
        var fitted = font.plainSubstrByWidth(label, x1 - x0 - 5);
        text(g, fitted, x0 + 3, y0 + 2, !enabled ? 0xFF5E574E : selected ? GOLD : MUTED);
    }

    /** The mocks' slim scroll bar: a track and a thumb sized to how much of the list shows. */
    protected void scrollbar(GuiGraphics g, int x, int y0, int y1, int offset, int visible, int total) {
        frame(g, x, y0, x + 6, y1, MUTED, DIM);

        if (total <= visible) {
            frame(g, x + 1, y0 + 1, x + 5, y1 - 1, CREAM, 0xFFC6C6C6);
            return;
        }

        var track = y1 - y0 - 2;
        var length = Math.max(6, track * visible / total);
        var top = y0 + 1 + (track - length) * offset / Math.max(1, total - visible);
        frame(g, x + 1, top, x + 5, top + length, CREAM, 0xFFC6C6C6);
    }

    /** Is the mouse (screen-relative) inside the box? */
    protected static boolean in(double mx, double my, int x0, int y0, int x1, int y1) {
        return mx >= x0 && mx < x1 && my >= y0 && my < y1;
    }

    protected static int clampScroll(int offset, int visible, int total) {
        return Math.max(0, Math.min(offset, Math.max(0, total - visible)));
    }

    protected static <T> T at(List<T> list, int index, T fallback) {
        return index >= 0 && index < list.size() ? list.get(index) : fallback;
    }
}
