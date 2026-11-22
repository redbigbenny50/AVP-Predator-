package com.predator.client.screen.arena;

import com.predator.Predator;
import com.predator.common.gameplay.arena.ArenaLoadout;
import com.predator.common.gameplay.arena.menu.ArenaLoadoutMenu;
import com.predator.common.network.packet.C2SArenaLoadoutNamePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Nov 8 - the loadout editor, at the approved mock's exact positions (arena_loadout_gui.png). */
public class ArenaLoadoutScreen extends ArenaScreen<ArenaLoadoutMenu> {

    private static final int ROWS = 7;

    private int scroll;

    private EditBox name;

    private int shownSelection = Integer.MIN_VALUE;

    private int shownCount = -1;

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
        button("SAVE", ArenaLoadoutMenu.SAVE, 220, 116, 262, 130);
        button("DELETE", ArenaLoadoutMenu.DELETE, 266, 116, 309, 130);
        button("DONE", ArenaLoadoutMenu.DONE, 220, 134, 309, 148);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        var selected = menu.data().get(ArenaLoadoutMenu.D_SELECTED);
        var count = ArenaClientData.loadouts().size();

        // A different loadout (or a fresh list) shows its saved name; typing never fights with it.
        if (selected != shownSelection || count != shownCount) {
            shownSelection = selected;
            shownCount = count;
            var saved = ArenaClientData.loadout(selected);

            if (saved != null && !name.isFocused()) {
                name.setValue(saved);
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
        if (in(mouseX - leftPos, mouseY - topPos, 11, 32, 104, 132)) {
            scroll += scrollY > 0 ? -1 : 1;
            return true;
        }

        return super.mouseScrolledFitted(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // While typing a name, the inventory key must not close the screen.
        if (name.isFocused() && keyCode != 256) { // 256 = GLFW_KEY_ESCAPE
            return name.keyPressed(keyCode, scanCode, modifiers) || name.canConsumeInput();
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
