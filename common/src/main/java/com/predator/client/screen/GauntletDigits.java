package com.predator.client.screen;

import com.predator.PredatorResources;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** The 16x22 yautja digit textures (0-9 and blank) for the gauntlet GUI, with a green set for "accepted". */
public final class GauntletDigits {

    public static final int WIDTH = 16;

    public static final int HEIGHT = 22;

    private static final ResourceLocation[] DIGITS = new ResourceLocation[10];

    /**
     * Separate green textures, not a tint: GUI tinting multiplies, so tinting the red digits green only darkens them.
     */
    private static final ResourceLocation[] DIGITS_GREEN = new ResourceLocation[10];

    private static final ResourceLocation BLANK = PredatorResources.location("textures/gui/gauntlet/yautja_blank.png");

    private static final ResourceLocation BLANK_GREEN = PredatorResources.location("textures/gui/gauntlet/yautja_blank_green.png");

    static {
        for (var digit = 0; digit < 10; digit++) {
            DIGITS[digit] = PredatorResources.location("textures/gui/gauntlet/yautja_" + digit + ".png");
            DIGITS_GREEN[digit] = PredatorResources.location("textures/gui/gauntlet/yautja_" + digit + "_green.png");
        }
    }

    private GauntletDigits() {
        throw new UnsupportedOperationException();
    }

    /** Draws digit {@code value} (0-9) or the blank for anything else; {@code accepted} uses the green set. */
    public static void draw(GuiGraphics graphics, int x, int y, int value, boolean accepted) {
        var isDigit = value >= 0 && value <= 9;
        var texture = accepted ? (isDigit ? DIGITS_GREEN[value] : BLANK_GREEN) : (isDigit ? DIGITS[value] : BLANK);

        graphics.blit(texture, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
    }
}
