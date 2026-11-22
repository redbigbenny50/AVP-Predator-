package com.predator.client.screen;

import com.predator.common.gameplay.workstation.MetalsmithMenu;
import com.predator.common.gameplay.workstation.sharpen.Sharpening;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Nov 8 - the Metalsmith Table, to the approved mock: WEAPON and EDGE on the left, the arrow to the output, HONE, and
 * the readout - the edge it will get ("DIAMOND EDGE / +2 DAMAGE / 96 HITS") and, when the weapon already has one, what
 * it replaces ("WAS +1 / 12 LEFT"). Every line fits the readout's 71px in the vanilla font (measured).
 */
public class MetalsmithScreen extends StationScreen<MetalsmithMenu> {

    private Button hone;

    public MetalsmithScreen(MetalsmithMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        hone = button("HONE", MetalsmithMenu.BUTTON_HONE, 38, 66, 86, 82);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        hone.active = menu.canHone();
    }

    @Override
    protected void drawPanel(GuiGraphics g, int mouseX, int mouseY) {
        text(g, "WEAPON", 12, 22, GOLD);
        text(g, "EDGE", 12, 53, GOLD);
        arrow(g, 38, 62, 48);
        frame(g, 90, 21, 166, 84, MUTED, WELL);

        var weapon = menu.weapon();
        var edge = Sharpening.Edge.of(menu.edgeMaterial());

        if (!menu.output().isEmpty()) {
            text(g, "TAKE OUTPUT", 93, 24, WARN);
            return;
        }

        if (weapon.isEmpty()) {
            text(g, "ADD A WEAPON", 93, 24, MUTED);
            return;
        }

        if (edge == null) {
            text(g, "ADD AN EDGE", 93, 24, MUTED);
        } else {
            text(g, edge.label(), 93, 24, GOLD);
            text(g, "+" + Sharpening.format(edge.bonus()) + " DAMAGE", 93, 36, CREAM);
            text(g, edge.hits() + " HITS", 93, 46, CREAM);
        }

        var old = Sharpening.edgeOf(weapon);

        if (old != null && old.hits() > 0) {
            text(g, "WAS +" + Sharpening.format(old.bonus()), 93, 58, MUTED);
            text(g, old.hits() + " LEFT", 93, 68, MUTED);
        }
    }
}
