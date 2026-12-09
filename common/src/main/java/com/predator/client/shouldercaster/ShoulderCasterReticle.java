package com.predator.client.shouldercaster;

import com.mojang.math.Axis;
import com.predator.common.gameplay.item.GauntletItem;
import com.predator.common.gameplay.item.gauntlet.CasterTargetingMode;
import com.predator.common.gameplay.item.gauntlet.GauntletAmmo;
import com.predator.common.gameplay.item.gauntlet.ShoulderCaster;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * The shoulder caster's first-person reticle: a red triangle whose sides slide in from outside and close, fully opaque,
 * at lock. Projected with the last frame's camera so it stays on the target's middle even with view bobbing.
 * <p>
 * Also the caster's two-line status readout (targeting mode and ready / stood down, each with its key), shown lower
 * right above the hotbar while the caster is selected and the mask is worn.
 */
public final class ShoulderCasterReticle {

    /** The same red as the lasers. */
    private static final int RED = 0xE81E25;

    /** The closed triangle's corner distance from its middle, GUI pixels. */
    private static final float RADIUS = 11.0F;

    /** How far out each side starts, GUI pixels. */
    private static final float SLIDE = 90.0F;

    /** How much of each side is drawn - the corners are left open, so it reads as three pieces closing in. */
    private static final float SIDE_FILL = 0.8F;

    private static final int THICKNESS = 2;

    /** How far in from the screen's right edge the readout's accent rule sits, GUI pixels. */
    private static final int STATUS_EDGE = 4;

    /** Vanilla's hotbar height: the readout sits above it, clear of anything drawn at hotbar level. */
    private static final int HOTBAR_HEIGHT = 22;

    /** The gap between the readout and the top of the hotbar, GUI pixels. */
    private static final int STATUS_LIFT = 4;

    private ShoulderCasterReticle() {
        throw new UnsupportedOperationException();
    }

    /**
     * Draws the reticle, if the shooter's view is first person and it has a target.
     *
     * @param graphics     the GUI
     * @param deltaTracker the frame's timing
     */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;

        if (player == null || minecraft.level == null || minecraft.options.hideGui || !minecraft.options.getCameraType().isFirstPerson()) {
            return;
        }

        if (minecraft.getCameraEntity() != player) {
            return;
        }

        status(graphics, minecraft, player);

        if (!ShoulderCasterClient.isActive(player)) {
            return;
        }

        Entity target = minecraft.level.getEntity(ShoulderCasterClient.targetId());

        if (target == null) {
            return;
        }

        var partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        var center = target.getPosition(partialTick).add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        var screen = CasterCameraMatrices.project(center, graphics.guiWidth(), graphics.guiHeight());

        if (screen == null) {
            return;
        }

        var progress = ShoulderCasterClient.lockProgress(partialTick);
        var closing = 1.0F - progress;
        var slide = SLIDE * closing * closing;
        var alpha = Math.round((0.3F + 0.7F * progress) * 255.0F);
        var color = alpha << 24 | RED;

        // An equilateral triangle, one corner up: the sides face down, up-left and up-right (screen y points down).
        var inradius = RADIUS * 0.5F;
        var half = Math.round(RADIUS * (float) Math.sqrt(3.0D) * SIDE_FILL * 0.5F);

        for (var side = 0; side < 3; side++) {
            var normal = 90.0F + side * 120.0F;
            var radians = Math.toRadians(normal);
            var distance = inradius + slide;
            var x = screen[0] + (float) Math.cos(radians) * distance;
            var y = screen[1] + (float) Math.sin(radians) * distance;

            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0.0F);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(normal + 90.0F));
            graphics.fill(-half, -THICKNESS / 2, half, THICKNESS - THICKNESS / 2, color);
            graphics.pose().popPose();
        }
    }

    /** The two status lines, while the caster is selected in the worn gauntlet and the mask is on. */
    private static void status(GuiGraphics graphics, Minecraft minecraft, Player player) {
        var gauntlet = GauntletItem.equipped(player);

        if (
            !ShoulderCaster.isLoaded(gauntlet) || GauntletItem.selected(gauntlet) != GauntletAmmo.PLASMA_CASTER || !ShoulderCaster
                .wearsMask(player)
        ) {
            return;
        }

        var font = minecraft.font;
        var targetKey = Component.keybind("key.avp_predator.caster_targeting").getString().toUpperCase(java.util.Locale.ROOT);
        var standKey = Component.keybind("key.avp_predator.caster_stand_down").getString().toUpperCase(java.util.Locale.ROOT);

        var mode = ShoulderCaster.mode(gauntlet);
        var down = ShoulderCaster.isStoodDown(gauntlet);

        var targeting = Component.translatable("gauntlet.avp_predator.caster.hud." + mode.serializedName()).getString() + " [" + targetKey
            + "]";
        var stance = Component.translatable("gauntlet.avp_predator.caster.hud." + (down ? "stood_down" : "ready")).getString()
            + " [" + standKey + "]";

        // Lower right, above the hotbar, right-aligned. With the mask's HUD frame showing it moves inside the frame.
        var right = graphics.guiWidth() - STATUS_EDGE - 4;
        var bottom = graphics.guiHeight() - HOTBAR_HEIGHT - STATUS_LIFT;

        if (com.predator.client.hud.MaskHud.isShowing(minecraft)) {
            right = com.predator.client.hud.MaskHud.readoutRight(graphics.guiWidth(), graphics.guiHeight()) - 4;
            bottom = Math.min(bottom, com.predator.client.hud.MaskHud.readoutBottom(graphics.guiWidth(), graphics.guiHeight()));
        }

        var top = bottom - (font.lineHeight * 2 + 2);
        // The readout takes the mask HUD's colour (red, or green in EM vision); the lock triangle stays red.
        var colour = com.predator.client.hud.MaskHud.color();
        var lit = 0xFF000000 | colour;
        var dim = 0x8C000000 | colour;

        graphics.drawString(
            font,
            targeting,
            right - font.width(targeting),
            top,
            mode != CasterTargetingMode.OFF && !down ? lit : dim,
            true
        );
        graphics.drawString(font, stance, right - font.width(stance), top + font.lineHeight + 2, down ? lit : dim, true);

        // The accent rule beside both lines, with small end caps - the smart gun HUD's chrome.
        var ruleX = right + 4;
        var ruleTop = top - 1;
        var ruleBottom = top + font.lineHeight * 2 + 2;
        graphics.fill(ruleX, ruleTop, ruleX + 1, ruleBottom, dim);
        graphics.fill(ruleX - 2, ruleTop, ruleX + 1, ruleTop + 1, dim);
        graphics.fill(ruleX - 2, ruleBottom - 1, ruleX + 1, ruleBottom, dim);
    }
}
