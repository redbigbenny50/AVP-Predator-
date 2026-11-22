package com.predator.client.screen.arena;

import com.predator.common.gameplay.arena.menu.ArenaAltarMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Nov 8 - the Arena Altar's fight screen, at the approved mock's exact positions (arena_altar_gui.png). */
public class ArenaAltarScreen extends ArenaScreen<ArenaAltarMenu> {

    private static final int MOD_ROWS = 4;

    private static final int MOB_ROWS = 4;

    private static final int LOADOUT_ROWS = 2;

    private int modScroll;

    private int mobScroll;

    private int loadoutScroll;

    private Button minus;

    private Button plus;

    private Button edit;

    private Button rewards;

    public ArenaAltarScreen(ArenaAltarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        minus = button("-", ArenaAltarMenu.COUNT_DOWN, 110, 75, 124, 89);
        plus = button("+", ArenaAltarMenu.COUNT_UP, 194, 75, 208, 89);
        edit = button("EDIT", ArenaAltarMenu.EDIT, 110, 136, 208, 149);
        rewards = button("REWARDS", ArenaAltarMenu.REWARDS, 214, 104, 309, 118);
        button("START", ArenaAltarMenu.START, 214, 124, 309, 146);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        var set = menu.data().get(ArenaAltarMenu.D_MODE) == 1;
        minus.active = set;
        plus.active = set;
        var owner = (menu.data().get(ArenaAltarMenu.D_FLAGS) & ArenaAltarMenu.FLAG_EDIT) != 0;
        edit.active = owner;
        rewards.active = owner;
    }

    @Override
    protected void drawPanel(GuiGraphics g, int mouseX, int mouseY) {
        var data = menu.data();
        var ready = ArenaClientData.isFor(menu.containerId);
        var mods = ready ? ArenaClientData.mods() : java.util.List.<String>of();
        var mod = data.get(ArenaAltarMenu.D_MOD);
        var mobs = ready ? ArenaClientData.mobs(mod) : java.util.List.<ArenaClientData.Mob>of();
        var loadouts = ready ? ArenaClientData.loadouts() : java.util.List.<String>of();

        // OPPONENTS: the mods, then the chosen mod's mobs
        text(g, "OPPONENTS", 12, 21, GOLD);
        frame(g, 11, 30, 104, 86, MUTED, BG);
        modScroll = clampScroll(modScroll, MOD_ROWS, mods.size());

        for (int i = 0; i < MOD_ROWS && modScroll + i < mods.size(); i++) {
            row(g, mods.get(modScroll + i), 13, 32 + i * 13, 95, modScroll + i == mod, true);
        }

        scrollbar(g, 97, 31, 85, modScroll, MOD_ROWS, mods.size());
        frame(g, 11, 90, 104, 148, MUTED, BG);
        mobScroll = clampScroll(mobScroll, MOB_ROWS, mobs.size());

        for (int i = 0; i < MOB_ROWS && mobScroll + i < mobs.size(); i++) {
            var mob = mobs.get(mobScroll + i);
            row(g, mob.name(), 13, 92 + i * 13, 95, mobScroll + i == data.get(ArenaAltarMenu.D_MOB), mob.available());
        }

        scrollbar(g, 97, 91, 147, mobScroll, MOB_ROWS, mobs.size());

        // ROUNDS
        text(g, "ROUNDS", 111, 21, GOLD);
        var mode = data.get(ArenaAltarMenu.D_MODE);
        row(g, "DEFAULT", 110, 32, 208, mode == 0, true);
        row(g, "SET", 110, 46, 208, mode == 1, true);
        row(g, "ENDLESS", 110, 60, 208, mode == 2, true);
        frame(g, 126, 75, 192, 89, V_LO, 0xFF8B8B8B);
        var count = mode == 2 ? "-" : String.valueOf(data.get(ArenaAltarMenu.D_COUNT));
        text(g, count, 126 + (66 - font.width(count)) / 2 + 1, 78, 0xFFFFFFFF);

        // LOADOUT
        text(g, "LOADOUT", 111, 94, GOLD);
        frame(g, 110, 104, 208, 134, MUTED, BG);
        loadoutScroll = clampScroll(loadoutScroll, LOADOUT_ROWS, loadouts.size());

        if (loadouts.isEmpty()) {
            text(g, "NONE SAVED", 113, 108, MUTED);
        }

        for (int i = 0; i < LOADOUT_ROWS && loadoutScroll + i < loadouts.size(); i++) {
            row(
                g,
                loadouts.get(loadoutScroll + i).toUpperCase(java.util.Locale.ROOT),
                112,
                106 + i * 14,
                199,
                loadoutScroll + i == data.get(ArenaAltarMenu.D_LOADOUT),
                true
            );
        }

        scrollbar(g, 201, 105, 133, loadoutScroll, LOADOUT_ROWS, loadouts.size());

        // OFFERING and the readout
        text(g, "OFFERING", 215, 21, GOLD);
        frame(g, 214, 54, 309, 100, MUTED, WELL);
        var offering = data.get(ArenaAltarMenu.D_OFFERING);

        if (offering == 0) {
            text(g, "NO OFFERING", 217, 58, MUTED);
        } else {
            var times = offering % 2 == 0 ? "x" + (offering / 2) : "x" + (offering / 2) + ".5";
            text(g, "REWARD " + times, 217, 58, JADE);
            text(g, "DIFFICULTY " + times, 217, 70, WARN);
        }

        text(g, "FIGHTERS " + data.get(ArenaAltarMenu.D_FIGHTERS), 217, 82, CREAM);
    }

    @Override
    protected boolean mouseClickedFitted(double mouseX, double mouseY, int button) {
        var mx = mouseX - leftPos;
        var my = mouseY - topPos;
        var ready = ArenaClientData.isFor(menu.containerId);

        if (ready && button == 0) {
            for (int i = 0; i < MOD_ROWS; i++) {
                if (in(mx, my, 13, 32 + i * 13, 95, 44 + i * 13) && modScroll + i < ArenaClientData.mods().size()) {
                    mobScroll = 0;
                    press(ArenaAltarMenu.MOD + modScroll + i);
                    return true;
                }
            }

            var mobs = ArenaClientData.mobs(menu.data().get(ArenaAltarMenu.D_MOD));

            for (int i = 0; i < MOB_ROWS; i++) {
                if (in(mx, my, 13, 92 + i * 13, 95, 104 + i * 13) && mobScroll + i < mobs.size() && mobs.get(mobScroll + i).available()) {
                    press(ArenaAltarMenu.MOB + mobScroll + i);
                    return true;
                }
            }

            for (int i = 0; i < 3; i++) {
                if (in(mx, my, 110, 32 + i * 14, 208, 44 + i * 14)) {
                    press(ArenaAltarMenu.MODE_DEFAULT + i);
                    return true;
                }
            }

            for (int i = 0; i < LOADOUT_ROWS; i++) {
                if (in(mx, my, 112, 106 + i * 14, 199, 118 + i * 14) && loadoutScroll + i < ArenaClientData.loadouts().size()) {
                    press(ArenaAltarMenu.LOADOUT + loadoutScroll + i);
                    return true;
                }
            }
        }

        return super.mouseClickedFitted(mouseX, mouseY, button);
    }

    @Override
    protected boolean mouseScrolledFitted(double mouseX, double mouseY, double scrollX, double scrollY) {
        var mx = mouseX - leftPos;
        var my = mouseY - topPos;
        var step = scrollY > 0 ? -1 : 1;

        if (in(mx, my, 11, 30, 104, 86)) {
            modScroll += step;
            return true;
        }

        if (in(mx, my, 11, 90, 104, 148)) {
            mobScroll += step;
            return true;
        }

        if (in(mx, my, 110, 104, 208, 134)) {
            loadoutScroll += step;
            return true;
        }

        return super.mouseScrolledFitted(mouseX, mouseY, scrollX, scrollY);
    }
}
