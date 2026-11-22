package com.predator.client.screen;

import com.predator.common.gameplay.wright.WrightCatalog;
import com.predator.common.gameplay.wright.WrightTableBlockEntity;
import com.predator.common.gameplay.wright.WrightTableMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Wright Table screen, built to the approved mock: every position, colour and label below is the mock's (320x300,
 * vanilla font, no text ever drawn smaller - labels that would not fit were reworded shorter instead).
 * <ul>
 * <li>Top: a carved-stone panel (grey frame, red-stone inner edge) with the SETS column, the CATALOGUE grid and search,
 * and the selected design's preview, MATERIALS (NEED/HAS, HAS amber when short) and status.</li>
 * <li>Bottom: Linked (touching chests and barrels), the 2-row Storage, the Inventory, and Craft: - count +, CRAFT (STOP
 * while running), the progress bar and the four outputs.</li>
 * </ul>
 */
public class WrightTableScreen extends FitContainerScreen<WrightTableMenu> {

    // Vanilla container colours, as in the mock.
    private static final int V_BG = 0xFFC6C6C6;

    private static final int V_HI = 0xFFFFFFFF;

    private static final int V_LO = 0xFF555555;

    private static final int V_EDGE = 0xFF000000;

    private static final int V_LABEL = 0xFF404040;

    private static final int V_FIELD = 0xFF8B8B8B;

    // The carved-stone panel.
    private static final int BG = 0xFF2B2826;

    private static final int WELL = 0xFF3D3936;

    private static final int GOLD = 0xFFE8C45C;

    private static final int MUTED = 0xFF9A8F80;

    private static final int DIM = 0xFF5A3F2C;

    private static final int WARN = 0xFFE07A4A;

    private static final int CREAM = 0xFFEFE6D2;

    private static final int JADE = 0xFF6FBE8E;

    private static final int FRAME_GREY = 0xFF929597;

    private static final int FRAME_RED = 0xFF7C766F;

    private static final int PROGRESS = 0xFF01EB0A;

    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");

    // Layout.
    private static final int SET_ROWS = 8;

    private static final int GRID_COLUMNS = 5;

    private static final int GRID_ROWS = 5;

    private static final int MATERIAL_ROWS = 3;

    private final String[] SET_LABELS;

    private int setIndex;

    private int setScroll;

    private int gridScroll;

    private int materialScroll;

    private int lastSelected = -2;

    private EditBox search;

    private Button craft;

    private final List<WrightCatalog.Design> visible = new ArrayList<>();

    public WrightTableScreen(WrightTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 320;
        imageHeight = 300;
        SET_LABELS = buildSetLabels(menu.kind());
    }

    /** Nov 8 - the SETS column of whichever catalog table this is (Wright or Armorer), ALL first. */
    private static String[] buildSetLabels(com.predator.common.gameplay.wright.CatalogKind kind) {
        var sets = kind.setLabels();
        var labels = new String[sets.size() + 1];
        labels[0] = "ALL";

        for (int i = 0; i < sets.size(); i++) {
            labels[i + 1] = sets.get(i);
        }

        return labels;
    }

    @Override
    protected void init() {
        super.init();
        search = new EditBox(font, leftPos + 97, topPos + 34, 96, 9, Component.literal("Search"));
        search.setBordered(false);
        search.setMaxLength(24);
        search.setTextColor(GOLD);
        search.setResponder(text -> {
            gridScroll = 0;
            refilter();
        });
        addRenderableWidget(search);

        addRenderableWidget(
            Button.builder(Component.literal("-"), button -> press(WrightTableMenu.COUNT_DOWN))
                .bounds(leftPos + 250, topPos + 164, 14, 14)
                .build()
        );
        addRenderableWidget(
            Button.builder(Component.literal("+"), button -> press(WrightTableMenu.COUNT_UP))
                .bounds(leftPos + 296, topPos + 164, 14, 14)
                .build()
        );
        craft = addRenderableWidget(
            Button.builder(Component.literal("CRAFT"), button -> press(menu.queued() > 0 ? WrightTableMenu.STOP : WrightTableMenu.CRAFT))
                .bounds(leftPos + 250, topPos + 181, 60, 16)
                .build()
        );
        refilter();
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private void refilter() {
        visible.clear();
        var query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);

        for (var design : menu.kind().designs()) {
            if (setIndex > 0 && design.set() != setIndex - 1) {
                continue;
            }

            if (
                !query.isEmpty() && !design.label().toLowerCase(Locale.ROOT).contains(query)
                    && !design.result().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
            ) {
                continue;
            }

            visible.add(design);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        craft.setMessage(Component.literal(menu.queued() > 0 ? "STOP" : "CRAFT"));

        if (menu.selected() != lastSelected) {
            lastSelected = menu.selected();
            materialScroll = 0;
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Drawing
    // ------------------------------------------------------------------------------------------------------------

    @Override
    protected void renderFitted(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderFitted(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        renderCatalogTooltips(graphics, mouseX, mouseY);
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

        // The carved-stone panel: grey frame, red-stone inner edge.
        frame(g, 7, 17, 313, 151, FRAME_GREY, BG);
        frame(g, 8, 18, 312, 150, FRAME_RED, BG);
        // ...and a darkened jungle plank panel inside the carved frame.
        WorkstationGuiTextures.tile(g, WorkstationGuiTextures.PANEL, x + 9, y + 19, x + 311, y + 149, WorkstationGuiTextures.PANEL_SHADE);

        drawSets(g);
        drawCatalog(g);
        drawSelected(g);
        drawLower(g);
    }

    private void drawSets(GuiGraphics g) {
        text(g, "SETS", 12, 21, GOLD);

        for (int row = 0; row < SET_ROWS; row++) {
            int index = setScroll + row;

            if (index >= SET_LABELS.length) {
                break;
            }

            int y = 32 + row * 14;
            boolean selected = index == setIndex;
            frame(g, 11, y, 82, y + 12, selected ? GOLD : MUTED, selected ? DIM : WELL);
            text(g, SET_LABELS[index], 14, y + 2, selected ? GOLD : MUTED);
        }

        scrollbar(g, 83, 32, 89, 142, SET_ROWS, SET_LABELS.length, setScroll);
    }

    private void drawCatalog(GuiGraphics g) {
        text(g, "CATALOGUE", 95, 21, GOLD);
        frame(g, 94, 32, 196, 44, MUTED, WELL);

        if (search.getValue().isEmpty() && !search.isFocused()) {
            text(g, "Search...", 97, 34, MUTED);
        }

        int first = gridScroll * GRID_COLUMNS;

        for (int cell = 0; cell < GRID_COLUMNS * GRID_ROWS; cell++) {
            int cx = 95 + (cell % GRID_COLUMNS) * 18;
            int cy = 48 + (cell / GRID_COLUMNS) * 18;
            int index = first + cell;
            var design = index < visible.size() ? visible.get(index) : null;
            boolean selected = design != null && design.index() == menu.selected();
            frame(g, cx - 1, cy - 1, cx + 17, cy + 17, selected ? GOLD : MUTED, WELL);

            if (design != null) {
                g.renderItem(design.result(), leftPos + cx, topPos + cy);
            }
        }

        int rows = (visible.size() + GRID_COLUMNS - 1) / GRID_COLUMNS;
        scrollbar(g, 186, 47, 192, 137, GRID_ROWS, rows, gridScroll);
        var count = visible.size();
        text(g, count + (count == 1 ? " DESIGN" : " DESIGNS"), 95, 140, MUTED);
    }

    private void drawSelected(GuiGraphics g) {
        var design = menu.kind().get(menu.selected());
        frame(g, 198, 31, 311, 72, MUTED, WELL);
        text(g, "MATERIALS", 199, design != null && menu.kind().hasReplicas(design) ? 91 : 77, MUTED);

        if (design == null) {
            text(g, "PICK A DESIGN", 199, 21, MUTED);
            return;
        }

        text(g, design.label(), 199, 21, GOLD);
        textRight(g, design.footprint(), 310, 21, MUTED);

        // The preview: the design's item at twice size, centred in the frame - or, on the Armorer Table, at the left
        // with its stat lines beside it (the approved mock: "ARMOR 13", "ACID PROOF").
        var stats = menu.kind() == com.predator.common.gameplay.wright.CatalogKind.ARMORER
            ? com.predator.common.gameplay.wright.ArmorerCatalog.stats(design)
            : List.<String>of();
        var pose = g.pose();
        pose.pushPose();
        pose.translate(leftPos + (stats.isEmpty() ? 239 : 206), topPos + 36, 0);
        pose.scale(2.0F, 2.0F, 1.0F);
        g.renderItem(design.result(), 0, 0);
        pose.popPose();

        for (int line = 0; line < stats.size(); line++) {
            var stat = stats.get(line);
            text(g, stat, 244, 38 + line * 11, stat.startsWith("ACID") ? JADE : stat.startsWith("ARMOR") ? CREAM : MUTED);
        }

        // Nov 8 - a weapon statue on the Mason Table: the STONE / IRON / GOLD toggle under the preview, and the
        // materials (with the replica's) move down to two rows - the approved Mason mock.
        var toggle = menu.kind().hasReplicas(design);

        if (toggle) {
            int bx = 199;

            for (int i = 0; i < REPLICAS.length; i++) {
                int w = font.width(REPLICAS[i]) + 6;
                boolean on = menu.replica() == i;
                frame(g, bx, 75, bx + w, 87, on ? GOLD : MUTED, on ? DIM : WELL);
                text(g, REPLICAS[i], bx + 3, 77, on ? GOLD : MUTED);
                bx += w + 2;
            }
        }

        var costs = menu.kind().costs(design, menu.replica());
        int rows = rows(design);
        int maxScroll = Math.max(0, costs.size() - rows);
        materialScroll = Math.min(materialScroll, maxScroll);

        for (int row = 0; row < rows; row++) {
            int part = materialScroll + row;

            if (part >= costs.size()) {
                break;
            }

            var cost = costs.get(part);
            int y = materialsTop(design) + row * 16;
            g.renderItem(cost.stack(), leftPos + 199, topPos + y);
            text(g, "NEED " + cost.count(), 218, y + 4, GOLD);
            int have = menu.have(part);
            // "HAS", not "HAVE": with a two-digit NEED, "HAVE nn" would touch it (checked with the vanilla font
            // widths).
            textRight(g, "HAS " + (have > 99 ? "99+" : String.valueOf(have)), 302, y + 4, have >= cost.count() ? GOLD : WARN);
        }

        scrollbar(g, 305, materialsTop(design) - 1, 311, 136, rows, costs.size(), materialScroll);

        var status = menu.status();

        if (status == WrightTableBlockEntity.Status.MISSING) {
            text(g, "MISSING ITEMS", 199, 140, WARN);
        } else if (status == WrightTableBlockEntity.Status.FULL) {
            text(g, "OUTPUT FULL", 199, 140, WARN);
        } else if (menu.queued() > 0) {
            text(g, "QUEUED " + menu.queued(), 199, 140, GOLD);
        } else {
            text(g, "TIME " + menu.kind().craftTicks() / 20 + "S", 199, 140, MUTED);
        }
    }

    private void drawLower(GuiGraphics g) {
        g.drawString(font, "Linked", leftPos + 8, topPos + 154, WorkstationGuiTextures.FRAME_LABEL, true);
        g.drawString(font, "Storage", leftPos + 79, topPos + 154, WorkstationGuiTextures.FRAME_LABEL, true);
        g.drawString(font, "Inventory", leftPos + 79, topPos + 205, WorkstationGuiTextures.FRAME_LABEL, true);
        g.drawString(font, "Craft", leftPos + 250, topPos + 154, WorkstationGuiTextures.FRAME_LABEL, true);

        frame(g, 7, 164, 61, 186, MUTED, BG);
        centred(g, "TOUCHING", 7, 164, 61, 175, MUTED);
        int linked = menu.linked();
        centred(g, linked == 0 ? "NONE" : linked + (linked == 1 ? " CHEST" : " CHESTS"), 7, 174, 61, 185, GOLD);

        for (var slot : menu.slots) {
            g.blitSprite(SLOT, leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18);
        }

        // The count field between - and +.
        frame(g, 265, 164, 295, 178, V_LO, V_FIELD);
        var count = String.valueOf(menu.count());
        g.drawString(font, count, leftPos + 265 + (30 - font.width(count)) / 2 + 1, topPos + 167, 0xFFFFFFFF, false);

        // Progress.
        frame(g, 250, 199, 310, 203, V_LO, V_FIELD);
        int filled = 58 * Math.max(0, Math.min(100, menu.progress())) / 100;

        if (filled > 0) {
            g.fill(leftPos + 251, topPos + 200, leftPos + 251 + filled, topPos + 202, PROGRESS);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 6, WorkstationGuiTextures.FRAME_LABEL, true);
    }

    private void renderCatalogTooltips(GuiGraphics g, int mouseX, int mouseY) {
        int mx = mouseX - leftPos;
        int my = mouseY - topPos;
        var hovered = gridAt(mx, my);

        if (hovered != null) {
            g.renderTooltip(font, hovered.result(), mouseX, mouseY);
            return;
        }

        var design = menu.kind().get(menu.selected());

        if (design != null && mx >= 199 && mx < 215) {
            var costs = menu.kind().costs(design, menu.replica());

            for (int row = 0; row < rows(design); row++) {
                int part = materialScroll + row;
                int y = materialsTop(design) + row * 16;

                if (part < costs.size() && my >= y && my < y + 16) {
                    g.renderTooltip(font, costs.get(part).stack(), mouseX, mouseY);
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Input
    // ------------------------------------------------------------------------------------------------------------

    private WrightCatalog.Design gridAt(int mx, int my) {
        if (mx < 95 || my < 48 || mx >= 95 + GRID_COLUMNS * 18 || my >= 48 + GRID_ROWS * 18) {
            return null;
        }

        int cell = ((my - 48) / 18) * GRID_COLUMNS + (mx - 95) / 18;
        int index = gridScroll * GRID_COLUMNS + cell;
        return index < visible.size() ? visible.get(index) : null;
    }

    @Override
    protected boolean mouseClickedFitted(double mouseX, double mouseY, int button) {
        int mx = (int) mouseX - leftPos;
        int my = (int) mouseY - topPos;

        if (button == 0) {
            if (mx >= 11 && mx < 82 && my >= 32 && my < 32 + SET_ROWS * 14) {
                int index = setScroll + (my - 32) / 14;

                if (index < SET_LABELS.length && (my - 32) % 14 < 12) {
                    setIndex = index;
                    gridScroll = 0;
                    refilter();
                    return true;
                }
            }

            var design = gridAt(mx, my);

            if (design != null) {
                press(WrightTableMenu.SELECT + design.index());
                return true;
            }

            var selected = menu.kind().get(menu.selected());

            if (selected != null && menu.kind().hasReplicas(selected) && my >= 75 && my < 87) {
                int bx = 199;

                for (int i = 0; i < REPLICAS.length; i++) {
                    int w = font.width(REPLICAS[i]) + 6;

                    if (mx >= bx && mx < bx + w) {
                        press(WrightTableMenu.REPLICA + i);
                        return true;
                    }

                    bx += w + 2;
                }
            }
        }

        return super.mouseClickedFitted(mouseX, mouseY, button);
    }

    @Override
    protected boolean mouseScrolledFitted(double mouseX, double mouseY, double scrollX, double scrollY) {
        int mx = (int) mouseX - leftPos;
        int my = (int) mouseY - topPos;
        int step = scrollY > 0 ? -1 : 1;

        if (mx >= 11 && mx < 90 && my >= 32 && my < 143) {
            setScroll = clamp(setScroll + step, SET_LABELS.length - SET_ROWS);
            return true;
        }

        if (mx >= 94 && mx < 193 && my >= 47 && my < 138) {
            int rows = (visible.size() + GRID_COLUMNS - 1) / GRID_COLUMNS;
            gridScroll = clamp(gridScroll + step, rows - GRID_ROWS);
            return true;
        }

        if (mx >= 198 && mx < 312 && my >= 87 && my < 137) {
            var design = menu.kind().get(menu.selected());

            if (design != null) {
                materialScroll = clamp(materialScroll + step, menu.kind().costs(design, menu.replica()).size() - rows(design));
            }

            return true;
        }

        return super.mouseScrolledFitted(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // While typing in the search, the inventory key (E) must type, not close the screen.
        if (search.isFocused() && keyCode != 256) {
            return search.keyPressed(keyCode, scanCode, modifiers) || search.canConsumeInput() || super.keyPressed(
                keyCode,
                scanCode,
                modifiers
            );
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** The Mason's replica toggle labels, in StatueReplica order. */
    private static final String[] REPLICAS = { "STONE", "IRON", "GOLD" };

    /** Three material rows normally; two under the replica toggle (the approved Mason mock). */
    private int rows(WrightCatalog.Design design) {
        return menu.kind().hasReplicas(design) ? 2 : MATERIAL_ROWS;
    }

    /** The first material row's y: 88 normally, 102 under the replica toggle. */
    private int materialsTop(WrightCatalog.Design design) {
        return menu.kind().hasReplicas(design) ? 102 : 88;
    }

    private static int clamp(int value, int max) {
        return Math.max(0, Math.min(Math.max(0, max), value));
    }

    // ------------------------------------------------------------------------------------------------------------
    // Drawing helpers (positions relative to the screen's top-left)
    // ------------------------------------------------------------------------------------------------------------

    private void frame(GuiGraphics g, int x0, int y0, int x1, int y1, int border, int fill) {
        g.fill(leftPos + x0, topPos + y0, leftPos + x1, topPos + y1, border);
        g.fill(leftPos + x0 + 1, topPos + y0 + 1, leftPos + x1 - 1, topPos + y1 - 1, fill);
    }

    private void scrollbar(GuiGraphics g, int x0, int y0, int x1, int y1, int shown, int total, int scroll) {
        frame(g, x0, y0, x1, y1, MUTED, WELL);
        int track = y1 - y0 - 2;
        int thumb = total <= shown ? track : Math.max(6, track * shown / total);
        int range = Math.max(1, total - shown);
        int offset = total <= shown ? 0 : (track - thumb) * Math.min(scroll, range) / range;
        g.fill(leftPos + x0 + 1, topPos + y0 + 1 + offset, leftPos + x1 - 1, topPos + y0 + 1 + offset + thumb, MUTED);
    }

    private void text(GuiGraphics g, String text, int x, int y, int colour) {
        g.drawString(font, text, leftPos + x, topPos + y, colour, false);
    }

    private void textRight(GuiGraphics g, String text, int right, int y, int colour) {
        g.drawString(font, text, leftPos + right - font.width(text), topPos + y, colour, false);
    }

    private void centred(GuiGraphics g, String text, int x0, int y0, int x1, int y1, int colour) {
        g.drawString(font, text, leftPos + x0 + (x1 - x0 - font.width(text)) / 2 + 1, topPos + y0 + (y1 - y0 - 8) / 2 + 1, colour, false);
    }
}
