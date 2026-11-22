package com.predator.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 8 - a container screen that SHRINKS TO FIT when the window is too short for it ([stated] "Shrink to fit (layout
 * unchanged, smaller on small windows)").
 * <p>
 * GUI scale Auto only guarantees 320 x 240 units of screen, and the Wright Table (also the Mason and Armorer tables) is
 * 320 x 300, the arena screens 320 x 248, so they were cut off. When the GUI does not fit, the whole screen works in a
 * larger virtual space ({@link #width} and {@link #height} divided by {@link #fit}) and is drawn scaled down by
 * {@code fit}: the approved layout, slots, widgets and the background tint all stay in one consistent space, and only
 * the mouse is converted, once, here. On a window where it fits, {@code fit} is 1 and nothing changes.
 * <p>
 * ⚠ Minecraft calls the most-derived mouse method first, so subclasses must NOT override {@code render} or the mouse
 * methods: they override the {@code ...Fitted} versions, which receive coordinates already converted.
 */
public abstract class FitContainerScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {

    /** Room kept around the GUI, in units, so it never touches the window edge. */
    private static final int MARGIN = 4;

    /** 1 when the GUI fits; below 1 it is drawn that much smaller. */
    protected float fit = 1.0F;

    protected FitContainerScreen(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        // The real size always comes from the window: init can run again (rebuildWidgets) with width/height already
        // virtual, which would shrink twice.
        var window = Minecraft.getInstance().getWindow();
        int realWidth = window.getGuiScaledWidth();
        int realHeight = window.getGuiScaledHeight();
        fit = Math.min(1.0F, Math.min(realWidth / (float) (imageWidth + MARGIN), realHeight / (float) (imageHeight + MARGIN)));
        width = (int) Math.ceil(realWidth / fit);
        height = (int) Math.ceil(realHeight / fit);
        super.init();
    }

    @Override
    public final void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.pose().pushPose();
        graphics.pose().scale(fit, fit, 1.0F);
        renderFitted(graphics, (int) (mouseX / fit), (int) (mouseY / fit), partialTick);
        graphics.pose().popPose();
    }

    /** The screen's own drawing, in the GUI's (virtual) space. */
    protected void renderFitted(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public final boolean mouseClicked(double mouseX, double mouseY, int button) {
        return mouseClickedFitted(mouseX / fit, mouseY / fit, button);
    }

    protected boolean mouseClickedFitted(double mouseX, double mouseY, int button) {
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public final boolean mouseReleased(double mouseX, double mouseY, int button) {
        return mouseReleasedFitted(mouseX / fit, mouseY / fit, button);
    }

    protected boolean mouseReleasedFitted(double mouseX, double mouseY, int button) {
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public final boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return mouseDraggedFitted(mouseX / fit, mouseY / fit, button, dragX / fit, dragY / fit);
    }

    protected boolean mouseDraggedFitted(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public final boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return mouseScrolledFitted(mouseX / fit, mouseY / fit, scrollX, scrollY);
    }

    protected boolean mouseScrolledFitted(double mouseX, double mouseY, double scrollX, double scrollY) {
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public final void mouseMoved(double mouseX, double mouseY) {
        super.mouseMoved(mouseX / fit, mouseY / fit);
    }
}
