package com.predator.client.screen.arena;

import com.predator.common.gameplay.arena.menu.ArenaRewardsMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Nov 8 - the round-reward editor, at the approved mock's exact positions (arena_rewards_gui.png). */
public class ArenaRewardsScreen extends ArenaScreen<ArenaRewardsMenu> {

    public ArenaRewardsScreen(ArenaRewardsMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        button("CLEAR", ArenaRewardsMenu.CLEAR, 12, 124, 72, 146);
        button("SAVE", ArenaRewardsMenu.SAVE, 180, 124, 240, 146);
        button("DONE", ArenaRewardsMenu.DONE, 248, 124, 309, 146);
    }

    @Override
    protected void drawPanel(GuiGraphics g, int mouseX, int mouseY) {
        text(g, "DROPS PER ROUND", 12, 21, GOLD);
        frame(g, 180, 32, 309, 104, MUTED, WELL);
        text(g, "ARENA ONLY", 183, 36, GOLD);
        text(g, "GONE WHEN YOU", 183, 48, CREAM);
        text(g, "LEAVE", 183, 58, CREAM);
        text(g, "NO BLOCKS OR", 183, 72, MUTED);
        text(g, "VALUABLES", 183, 82, MUTED);
        text(g, "NOT ALLOWED", 183, 92, WARN);
        text(g, "WEAPONS, AMMO, FOOD,", 12, 76, MUTED);
        text(g, "POTIONS AND HEALING", 12, 86, MUTED);
    }
}
