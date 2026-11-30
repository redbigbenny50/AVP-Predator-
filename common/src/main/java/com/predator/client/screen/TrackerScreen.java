package com.predator.client.screen;

import com.predator.common.gameplay.workstation.TrackerMenu;
import com.predator.common.gameplay.workstation.bounty.Bounties;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Nov 8 - the Tracker Table, to the approved mock: MAP with RANK / TIER beneath it, and the three bounty rows like an
 * enchanting table's (quarry icon, "3 RUNNERS", "+3 HONOR"). A row lights gold under the mouse; with no empty map in
 * the slot the rows show but cannot be taken. Every row label fits its 97px in the vanilla font (measured).
 * <p>
 * Nov 29 - the daily limit: "5 LEFT TODAY" sits right-aligned on the title line (the title ends at x 87, this starts at
 * x 96 or later, so they never touch). At 0 it turns to the warning colour and the rows grey out like they do with no
 * map.
 */
public class TrackerScreen extends StationScreen<TrackerMenu> {

    public TrackerScreen(TrackerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private static int rowTop(int row) {
        return 20 + row * 22;
    }

    private int rowAt(double mouseX, double mouseY) {
        var x = mouseX - leftPos;
        var y = mouseY - topPos;

        for (int row = 0; row < Bounties.OFFERS; row++) {
            if (x >= 46 && x < 166 && y >= rowTop(row) && y < rowTop(row) + 20) {
                return row;
            }
        }

        return -1;
    }

    @Override
    protected void drawPanel(GuiGraphics g, int mouseX, int mouseY) {
        text(g, "MAP", 13, 22, GOLD);
        text(g, "RANK", 13, 57, MUTED);
        text(g, "TIER " + menu.tier(), 11, 68, CREAM);
        var hover = rowAt(mouseX + leftPos, mouseY + topPos);
        var left = menu.left();

        if (left >= 0) {
            var label = left + " LEFT TODAY";
            g.drawString(
                font,
                label,
                leftPos + 168 - font.width(label),
                topPos + 6,
                left == 0 ? WARN : WorkstationGuiTextures.FRAME_LABEL,
                true
            );
        }

        for (int row = 0; row < Bounties.OFFERS; row++) {
            var quarry = menu.quarry(row);
            int y0 = rowTop(row);
            var lit = quarry != null && menu.canTake() && row == hover;
            frame(g, 46, y0, 166, y0 + 20, lit ? GOLD : MUTED, lit ? DIM : WELL);

            if (quarry == null) {
                continue;
            }

            g.renderItem(quarry.icon(), leftPos + 48, topPos + y0 + 2);
            var usable = menu.canTake();
            text(g, quarry.label(menu.need(row)), 67, y0 + 2, !usable ? MUTED : lit ? GOLD : CREAM);
            text(g, "+" + menu.honor(row) + " HONOR", 67, y0 + 11, usable ? JADE : MUTED);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        var row = rowAt(mouseX, mouseY);

        if (button == 0 && row >= 0 && menu.canTake() && menu.quarry(row) != null) {
            press(row);
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }
}
