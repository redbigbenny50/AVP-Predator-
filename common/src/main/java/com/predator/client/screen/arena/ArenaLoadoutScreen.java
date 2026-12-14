package com.predator.client.screen.arena;

import com.predator.Predator;
import com.predator.common.gameplay.arena.ArenaLoadout;
import com.predator.common.gameplay.arena.menu.ArenaLoadoutMenu;
import com.predator.common.network.packet.C2SArenaLoadoutNamePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The loadout editor, at the approved mock's exact positions (arena_loadout_gui.png). */
public class ArenaLoadoutScreen extends ArenaScreen<ArenaLoadoutMenu> {

    private static final int ROWS = 7;

    private int scroll;

    private EditBox name;

    private net.minecraft.client.gui.components.Button save;

    private boolean shownDirty;

    private int shownSelection = Integer.MIN_VALUE;

    private int shownCount = -1;

    /** What is waiting on the "save changes?" prompt: nothing, the DONE button, or closing the screen. */
    private enum Pending {
        NONE,
        DONE,
        CLOSE
    }

    private Pending pending = Pending.NONE;

    /** Set once the player has answered the prompt, so the close that follows does not ask again. */
    private boolean answered;

    // The prompt, in panel coordinates: a box over the middle of the panel with three buttons.
    private static final int PX0 = 60, PY0 = 52, PX1 = 260, PY1 = 108;

    private static final int BY0 = 86, BY1 = 100;

    private static final int[][] PROMPT_BUTTONS = { { 66, 118 }, { 122, 198 }, { 202, 254 } };

    private static final String[] PROMPT_LABELS = { "SAVE", "DON'T SAVE", "CANCEL" };

    public ArenaLoadoutScreen(ArenaLoadoutMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        name = new EditBox(font, leftPos + 143, topPos + 21, 164, 10, Component.literal("NAME"));
        name.setBordered(false);
        name.setMaxLength(ArenaLoadout.NAME_MAX);
        name.setTextColor(CREAM);
        name.setResponder(value -> Predator.MOD.networking().sendToServer(new C2SArenaLoadoutNamePayload(menu.containerId, value)));
        addRenderableWidget(name);
        button("NEW", ArenaLoadoutMenu.NEW, 11, 135, 104, 149);
        save = button("SAVE", ArenaLoadoutMenu.SAVE, 220, 116, 262, 130);
        shownDirty = false;
        button("DELETE", ArenaLoadoutMenu.DELETE, 266, 116, 309, 130);
        addRenderableWidget(
            net.minecraft.client.gui.components.Button.builder(Component.literal("DONE"), b -> askOr(Pending.DONE))
                .bounds(leftPos + 220, topPos + 134, 309 - 220, 148 - 134)
                .build()
        );
    }

    private boolean dirty() {
        return menu.data().get(ArenaLoadoutMenu.D_DIRTY) == 1;
    }

    /** With unsaved edits, ask first; otherwise do it straight away. */
    private void askOr(Pending action) {
        if (dirty() && !answered) {
            pending = action;
            name.setFocused(false);
            return;
        }

        run(action);
    }

    private void run(Pending action) {
        if (action == Pending.DONE) {
            press(ArenaLoadoutMenu.DONE);
        } else if (action == Pending.CLOSE) {
            answered = true;
            onClose();
        }
    }

    /** The answer to the prompt: 0 = save, 1 = don't save, 2 = cancel. */
    private void answer(int choice) {
        var action = pending;
        pending = Pending.NONE;

        if (choice == 2) {
            return;
        }

        if (choice == 0) {
            // Packets arrive in order, so the save lands before DONE or the close.
            press(ArenaLoadoutMenu.SAVE);
        }

        answered = true;
        run(action);
    }

    @Override
    public void onClose() {
        // Esc and the inventory key close through here: unsaved edits get the same question as DONE.
        if (dirty() && !answered) {
            pending = Pending.CLOSE;
            name.setFocused(false);
            return;
        }

        super.onClose();
    }

    @Override
    protected void renderFitted(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderFitted(graphics, mouseX, mouseY, partialTick);

        if (pending == Pending.NONE) {
            return;
        }

        // Drawn above the items and widgets.
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);
        graphics.fill(leftPos + 9, topPos + 19, leftPos + 311, topPos + 149, 0xA0000000);
        frame(graphics, PX0, PY0, PX1, PY1, GOLD, BG);
        var title = "SAVE CHANGES?";
        graphics.drawString(font, title, leftPos + (PX0 + PX1) / 2 - font.width(title) / 2, topPos + PY0 + 9, GOLD, false);
        var question = font.plainSubstrByWidth("This loadout has unsaved edits.", PX1 - PX0 - 10);
        graphics.drawString(font, question, leftPos + (PX0 + PX1) / 2 - font.width(question) / 2, topPos + PY0 + 20, CREAM, false);
        var mx = mouseX - leftPos;
        var my = mouseY - topPos;

        for (int i = 0; i < PROMPT_BUTTONS.length; i++) {
            var x0 = PROMPT_BUTTONS[i][0];
            var x1 = PROMPT_BUTTONS[i][1];
            var hover = in(mx, my, x0, BY0, x1, BY1);
            frame(graphics, x0, BY0, x1, BY1, hover ? GOLD : MUTED, hover ? DIM : WELL);
            var label = font.plainSubstrByWidth(PROMPT_LABELS[i], x1 - x0 - 4);
            graphics.drawString(
                font,
                label,
                leftPos + (x0 + x1) / 2 - font.width(label) / 2,
                topPos + BY0 + 3,
                hover ? GOLD : CREAM,
                false
            );
        }

        graphics.pose().popPose();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        var selected = menu.data().get(ArenaLoadoutMenu.D_SELECTED);
        var count = ArenaClientData.loadouts().size();

        // Unsaved edits light SAVE gold, and DONE or closing asks before dropping them.
        var dirty = menu.data().get(ArenaLoadoutMenu.D_DIRTY) == 1;

        if (dirty != shownDirty) {
            shownDirty = dirty;
            answered = false;
            save.setMessage(dirty ? Component.literal("SAVE").withColor(GOLD & 0xFFFFFF) : Component.literal("SAVE"));
            save.setTooltip(dirty ? net.minecraft.client.gui.components.Tooltip.create(Component.literal("Unsaved changes")) : null);
        }

        // A different loadout (or a fresh list) shows its saved name; typing never fights with it.
        if (selected != shownSelection || count != shownCount) {
            shownSelection = selected;
            shownCount = count;
            var saved = ArenaClientData.loadout(selected);

            if (!name.isFocused()) {
                if (saved != null) {
                    name.setValue(saved);
                } else if (selected < 0) {
                    // The list is empty: show the blank loadout's name, not the one just deleted.
                    name.setValue(ArenaLoadoutMenu.BLANK_NAME);
                }
            }
        }
    }

    @Override
    protected void drawPanel(GuiGraphics g, int mouseX, int mouseY) {
        var loadouts = ArenaClientData.isFor(menu.containerId) ? ArenaClientData.loadouts() : java.util.List.<String>of();
        text(g, "LOADOUTS", 12, 21, GOLD);
        frame(g, 11, 32, 104, 132, MUTED, BG);
        scroll = clampScroll(scroll, ROWS, loadouts.size());

        for (int i = 0; i < ROWS && scroll + i < loadouts.size(); i++) {
            row(
                g,
                loadouts.get(scroll + i).toUpperCase(java.util.Locale.ROOT),
                13,
                34 + i * 14,
                95,
                scroll + i == menu.data().get(ArenaLoadoutMenu.D_SELECTED),
                true
            );
        }

        scrollbar(g, 97, 33, 131, scroll, ROWS, loadouts.size());
        text(g, "NAME", 111, 21, GOLD);
        frame(g, 140, 19, 309, 31, MUTED, WELL);
        text(g, "HOTBAR", 136, 36, MUTED);
        text(g, "PACK", 136, 66, MUTED);
        row(g, "INFINITE AMMO", 136, 118, 216, menu.data().get(ArenaLoadoutMenu.D_AMMO) == 1, true);
    }

    @Override
    protected boolean mouseClickedFitted(double mouseX, double mouseY, int button) {
        var mx = mouseX - leftPos;
        var my = mouseY - topPos;

        // While the prompt shows, only its buttons take clicks.
        if (pending != Pending.NONE) {
            if (button == 0) {
                for (int i = 0; i < PROMPT_BUTTONS.length; i++) {
                    if (in(mx, my, PROMPT_BUTTONS[i][0], BY0, PROMPT_BUTTONS[i][1], BY1)) {
                        answer(i);
                        break;
                    }
                }
            }

            return true;
        }

        if (button == 0) {
            for (int i = 0; i < ROWS; i++) {
                if (in(mx, my, 13, 34 + i * 14, 95, 46 + i * 14) && scroll + i < ArenaClientData.loadouts().size()) {
                    name.setFocused(false);
                    press(ArenaLoadoutMenu.SELECT + scroll + i);
                    return true;
                }
            }

            if (in(mx, my, 136, 118, 216, 130)) {
                press(ArenaLoadoutMenu.AMMO);
                return true;
            }
        }

        return super.mouseClickedFitted(mouseX, mouseY, button);
    }

    @Override
    protected boolean mouseScrolledFitted(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (pending != Pending.NONE) {
            return true;
        }

        if (in(mouseX - leftPos, mouseY - topPos, 11, 32, 104, 132)) {
            scroll += scrollY > 0 ? -1 : 1;
            return true;
        }

        return super.mouseScrolledFitted(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // While the prompt shows, Esc cancels it and other keys do nothing.
        if (pending != Pending.NONE) {
            if (keyCode == 256) { // 256 = GLFW_KEY_ESCAPE
                answer(2);
            }

            return true;
        }

        // While typing a name, the inventory key must not close the screen.
        if (name.isFocused() && keyCode != 256) { // 256 = GLFW_KEY_ESCAPE
            return name.keyPressed(keyCode, scanCode, modifiers) || name.canConsumeInput();
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
