package com.predator.client.screen;

import com.predator.Predator;
import com.predator.PredatorResources;
import com.predator.client.input.keybind.PredatorKeybindingRegistry;
import com.predator.common.gameplay.gauntlet.destruct.GauntletSelfDestruct;
import com.predator.common.gameplay.menu.GauntletMenu;
import com.predator.common.network.packet.C2SArmGauntletPayload;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * The wrist gauntlet screen. The texture is a 256x256 sheet with a 176x166 panel at its top-left, the vanilla container
 * layout, so {@link GauntletMenu} uses vanilla inventory coordinates unchanged.
 */
public class GauntletScreen extends AbstractContainerScreen<GauntletMenu> {

    private static final ResourceLocation TEXTURE = PredatorResources.location("textures/gui/wrist_gui.png");

    /** The four self-destruct panels on the GUI art: 16x22 each, y 40, x 48 / 68 / 88 / 108. */
    private static final int[] PANEL_X = { 48, 68, 88, 108 };

    private static final int PANEL_Y = 40;

    private static final int ARMED_MESSAGE_WIDTH = 100;

    /** Pixels between the message column and the window's left edge. */
    private static final int ARMED_MESSAGE_GAP = 8;

    private static final int ARMED_MESSAGE_Y = 40;

    /** Panel state while the screen is open: -1 blank, 9 set. Rebuilt from the stack when it opens. */
    private final int[] panels = new int[GauntletSelfDestruct.PANELS];

    /** See {@link #keyPressed} — set when G closed the screen, consumed by the very next PRESS the handler sees. */
    private static boolean suppressNextOpen;

    /** {@return whether the open handler should swallow this PRESS, clearing the flag either way} */
    public static boolean consumeSuppressedOpen() {
        var suppressed = suppressNextOpen;

        suppressNextOpen = false;

        return suppressed;
    }

    /** Called on RELEASE so a suppression that was never consumed cannot eat a later, real press. */
    public static void clearSuppressedOpen() {
        suppressNextOpen = false;
    }

    public GauntletScreen(GauntletMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);

        imageWidth = 176;
        imageHeight = 166;

        // The inventory label at 72, the vanilla spot for a 166-high panel.
        inventoryLabelY = imageHeight - 94;

        var armed = GauntletSelfDestruct.isArmed(menu.getGauntlet());

        java.util.Arrays.fill(panels, armed ? 9 : -1);
    }

    /**
     * The arming panels: each click sets a panel to 9, and when all four read 9 the server is asked to arm. A click
     * while armed blanks them all and asks the server to cancel. Ignored while the countdown runs.
     */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (var panel = 0; panel < panels.length; panel++) {
                if (isOverPanel(panel, mouseX, mouseY)) {
                    clickPanel(panel);
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean isOverPanel(int panel, double mouseX, double mouseY) {
        var x = leftPos + PANEL_X[panel];
        var y = topPos + PANEL_Y;

        return mouseX >= x && mouseX < x + GauntletDigits.WIDTH && mouseY >= y && mouseY < y + GauntletDigits.HEIGHT;
    }

    private void clickPanel(int panel) {
        var gauntlet = menu.getGauntlet();

        if (GauntletSelfDestruct.isCounting(gauntlet)) {
            return;
        }

        var wasArmed = GauntletSelfDestruct.isArmed(gauntlet);

        if (wasArmed) {
            java.util.Arrays.fill(panels, -1);
            Predator.MOD.networking().sendToServer(new C2SArmGauntletPayload(C2SArmGauntletPayload.CANCEL));
            play(PredatorSoundEvents.GAUNTLET_DESTRUCT_ARMED_CANCEL.get(), 1.0F);
            return;
        }

        var firstClick = java.util.Arrays.stream(panels).allMatch(digit -> digit < 0);

        panels[panel] = 9;
        play(PredatorSoundEvents.GAUNTLET_DESTRUCT_DISARM_BUTTON.get(), 1.0F + panel * 0.08F);

        if (java.util.Arrays.stream(panels).allMatch(digit -> digit == 9)) {
            Predator.MOD.networking().sendToServer(new C2SArmGauntletPayload(C2SArmGauntletPayload.ARM));
            play(PredatorSoundEvents.GAUNTLET_DESTRUCT_ARMED.get(), 1.0F);
        } else if (firstClick) {
            // The client cannot read the prednuke rule; the server answers a probe with the "disabled" message.
            Predator.MOD.networking().sendToServer(new C2SArmGauntletPayload(C2SArmGauntletPayload.PROBE));
        }
    }

    private void play(net.minecraft.sounds.SoundEvent sound, float pitch) {
        var player = minecraft == null ? null : minecraft.player;

        if (player != null) {
            player.playSound(sound, 1.0F, pitch);
        }
    }

    // The wrist door's open/close clips are sent by the server (PredatorServerListener on open, GauntletMenu.removed
    // on close) so nearby players see them. Dispatching here too would restart the synced clip.

    @Override
    public void onClose() {
        super.onClose();
    }

    /**
     * The gauntlet key also closes the screen. Key presses go to the open screen, not the keybind tick, so the toggle
     * lives here, checked before super's inventory-key handling.
     */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (PredatorKeybindingRegistry.OPEN_GAUNTLET.get().v1().matches(keyCode, scanCode)) {
            // Set before closing: once onClose() clears the screen, vanilla also passes this press to the key
            // mapping, and the open handler would reopen the GUI next tick.
            suppressNextOpen = true;
            onClose();

            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        for (var panel = 0; panel < panels.length; panel++) {
            GauntletDigits.draw(graphics, leftPos + PANEL_X[panel], topPos + PANEL_Y, panels[panel], false);
        }
    }

    /** The title and inventory label in the bracer's grey, plus the armed warning to the left of the window. */
    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0xB4B4BA, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xB4B4BA, false);

        if (GauntletSelfDestruct.isArmed(menu.getGauntlet())) {
            // Left of the window so it covers nothing; GUI-local coords, so a negative x is off the left edge.
            graphics.drawWordWrap(
                font,
                Component.translatable("gauntlet.avp_predator.destruct.armed"),
                -ARMED_MESSAGE_WIDTH - ARMED_MESSAGE_GAP,
                ARMED_MESSAGE_Y,
                ARMED_MESSAGE_WIDTH,
                0xFF5555
            );
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // super.render draws the background (and the menu blur) itself; drawing it here too did it twice a frame.

        super.render(graphics, mouseX, mouseY, partialTick);

        renderTooltip(graphics, mouseX, mouseY);
    }
}
