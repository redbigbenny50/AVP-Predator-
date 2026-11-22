package com.predator.client.screen;

import com.predator.common.gameplay.workstation.ButcherMenu;
import com.predator.common.gameplay.workstation.feast.FeastMeat;
import com.predator.common.gameplay.workstation.feast.FeastPlatterBlock;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Nov 8 - the Butcher Block, to the approved mock: MEATS (three slots), PLATE, the arrow to the feast, COOK, and the
 * readout - the feast's buffs, "8 SERVINGS" and "5 MIN", or why it cannot cook yet. Every line fits the readout's 65px
 * in the vanilla font (measured).
 */
public class ButcherScreen extends StationScreen<ButcherMenu> {

    private Button cook;

    public ButcherScreen(ButcherMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        cook = button("COOK", ButcherMenu.BUTTON_COOK, 37, 70, 91, 84);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        cook.active = menu.state() == ButcherMenu.State.READY;
    }

    @Override
    protected void drawPanel(GuiGraphics g, int mouseX, int mouseY) {
        text(g, "MEATS", 11, 21, GOLD);
        text(g, "PLATE", 37, 40, GOLD);
        arrow(g, 60, 70, 59);
        frame(g, 96, 21, 166, 84, MUTED, WELL);

        var state = menu.state();
        var problem = switch (state) {
            case NO_MEAT -> "ADD MEAT";
            case SAME_MEAT -> "SAME MEAT";
            case NEED_MORE -> "NEED 3 EACH";
            case NO_PLATE -> "ADD A PLATE";
            case OUTPUT_FULL -> "TAKE OUTPUT";
            case READY -> null;
        };

        text(g, problem == null ? "FEAST" : problem, 99, 24, problem == null ? GOLD : state == ButcherMenu.State.NO_MEAT ? MUTED : WARN);
        var line = 0;

        for (var meat : menu.meats()) {
            text(g, meat.label(), 99, 35 + line * 9, CREAM);
            line++;
        }

        if (!menu.meats().isEmpty()) {
            text(g, FeastPlatterBlock.SERVINGS + " SERVINGS", 99, 62, MUTED);
            text(g, FeastMeat.DURATION / 1200 + " MIN", 99, 71, MUTED);
        }
    }
}
