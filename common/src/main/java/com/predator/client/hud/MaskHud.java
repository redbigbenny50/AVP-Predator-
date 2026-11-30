package com.predator.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.predator.PredatorResources;
import com.predator.client.vision.PredatorVisionAccessor;
import com.predator.common.gameplay.component.PredatorVisionMode;
import com.predator.common.gameplay.item.gauntlet.ShoulderCaster;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * Nov 21 - the predator mask's HUD: the red frame around the screen while the jungle predator helmet is worn.
 * <h2>His spec</h2>
 * <ul>
 * <li>[stated] his GPT concept, "this should fit right in as a hud border"; [stated] "use A the images" - his art, cut
 * into pieces (textures/gui/mask_hud), not a pixel redraw.</li>
 * <li>[stated] the top middle is a compass - N E S W letters under ticks that slide as the player turns.</li>
 * <li>[stated] the lines up and down the left and right edges are a pitch gauge - a chevron slides along them as the
 * player looks up or down; the middle tick is level.</li>
 * <li>[stated] "the triangle is added over the reticle to make it more yautja" - his triangle round the vanilla
 * crosshair (his own "+" is taken out of the art, so the vanilla crosshair and its attack indicator stay).</li>
 * <li>[stated] "show in all pred visions normal heat and em" - drawn as part of the HUD, which comes after the vision
 * has coloured the frame (GameRenderer runs the post effects before the GUI), so it is the same red in every mode.</li>
 * <li>[stated] Nov 21: "the red for the hud is good but em vision is entirely green can we change the hud elements to
 * be green so it better matches that vision mode" - red in normal and heat vision, the EM vision's own green (its
 * shader's entity green, 0, 1, 0.2) in EM. The textures are white and tinted here, so one set does both.</li>
 * <li>[stated] the {@code predMaskHud} game rule, on by default (PredatorGameRules.PRED_MASK_HUD, sent by the server in
 * MaskHudSync - game rules are not sent to clients on their own). F1 hides it with the rest of the HUD.</li>
 * </ul>
 * <h2>How it fits any screen</h2> All the numbers below are pixels of his 1670x942 concept, where the hotbar is drawn
 * at 3.19 image pixels per GUI pixel. Each piece is pinned to the edge (or the centre, or the hotbar) it sits against,
 * and the straight runs between pieces are a thin slice of his line stretched to fill the gap, so a wider or taller
 * screen gets longer lines rather than a stretched picture. On a screen smaller than the concept (in GUI pixels) the
 * whole frame is drawn smaller to fit, by {@link #scale}. The honeycomb down each side is one tile of his pattern
 * repeated, with the cells inside each bracket cut back to the edge side, as in his art.
 * <p>
 * Drawn first in the HUD (MixinGui_MaskHud), so the hotbar, hearts, crosshair, boss bars and everything else draw over
 * it, and the vignette or a pumpkin over it as over the rest of the screen.
 */
public final class MaskHud {

    /** One cut of his art: the texture and where it sat on the 1670x942 concept. */
    private record Piece(
        ResourceLocation texture,
        int x,
        int y,
        int width,
        int height
    ) {

        static Piece of(String name, int x, int y, int width, int height) {
            return new Piece(PredatorResources.location("textures/gui/mask_hud/" + name + ".png"), x, y, width, height);
        }
    }

    // ---- the pieces, copied from the cut list the textures were made with ----
    private static final Piece TOP_LEFT = Piece.of("top_left", 0, 0, 548, 136);

    private static final Piece TOP_RIGHT = Piece.of("top_right", 1122, 0, 548, 136);

    private static final Piece TOP_RUN_LEFT = Piece.of("top_run_left", 600, 74, 4, 26);

    private static final Piece TOP_RUN_RIGHT = Piece.of("top_run_right", 1066, 74, 4, 26);

    private static final Piece EMBLEM = Piece.of("emblem", 790, 14, 91, 94);

    private static final Piece TRIANGLE = Piece.of("triangle", 790, 410, 91, 78);

    private static final Piece HEX_LEFT = Piece.of("hex_left", 0, 139, 75, 57);

    private static final Piece HEX_RIGHT = Piece.of("hex_right", 1595, 139, 75, 57);

    private static final Piece BRACKET_LEFT = Piece.of("bracket_left", 17, 284, 39, 324);

    private static final Piece BRACKET_RIGHT = Piece.of("bracket_right", 1614, 284, 39, 324);

    private static final Piece BOTTOM_LEFT = Piece.of("bottom_left", 0, 790, 160, 126);

    private static final Piece BOTTOM_STEP_LEFT = Piece.of("bottom_step_left", 420, 862, 125, 54);

    private static final Piece BOTTOM_RUN_LEFT = Piece.of("bottom_run_left", 300, 866, 4, 26);

    private static final Piece BOTTOM_RIGHT = Piece.of("bottom_right", 1510, 790, 160, 126);

    private static final Piece BOTTOM_STEP_RIGHT = Piece.of("bottom_step_right", 1125, 862, 125, 54);

    private static final Piece BOTTOM_RUN_RIGHT = Piece.of("bottom_run_right", 1366, 866, 4, 26);

    private static final Piece TICK = Piece.of("tick", 828, 106, 13, 33);

    private static final Piece CHEVRON_LEFT = Piece.of("chevron", 30, 440, 34, 41);

    private static final Piece CHEVRON_RIGHT = Piece.of("chevron_right", 1606, 440, 34, 41);

    // ---- the concept's frame ----
    private static final float CONCEPT_WIDTH = 1670.0F;

    private static final float CONCEPT_HEIGHT = 942.0F;

    private static final float CONCEPT_CENTER_X = 835.0F;

    private static final float CONCEPT_CENTER_Y = 471.0F;

    /** His image pixels per GUI pixel, read off the hotbar in it (182 GUI px across 580 image px). */
    private static final float CONCEPT_PER_GUI = 3.19F;

    /** Where the hotbar's left and right edges are on the concept. */
    private static final float HOTBAR_LEFT = CONCEPT_CENTER_X - 91.0F * CONCEPT_PER_GUI;

    private static final float HOTBAR_RIGHT = CONCEPT_CENTER_X + 91.0F * CONCEPT_PER_GUI;

    /** His "+" - the point his triangle is drawn round, put on the screen's centre. */
    private static final float TRIANGLE_CENTER_Y = 457.0F;

    // ---- the compass ----
    /** His tick strip is 391 px across; it shows 90 degrees, so 45 either side of the heading. */
    private static final float COMPASS_PX_PER_DEGREE = 391.0F / 90.0F;

    private static final float COMPASS_HALF = 391.0F / 2.0F;

    /** The ticks fade out over the outer 40% of each side. */
    private static final float COMPASS_FADE_START = COMPASS_HALF * 0.6F;

    /** Where the ticks' texture starts above the tick itself, and where the line sits across it. */
    private static final float TICK_TOP = 102.0F;

    private static final float TICK_LINE_X = 6.0F;

    /** The tick texture's caps (glow plus the first and last 6 px of line), around a stretched middle. */
    private static final int TICK_CAP_TOP = 12;

    private static final int TICK_CAP_BOTTOM = 12;

    private static final int TICK_MINOR = 12;

    private static final int TICK_FIFTEEN = 16;

    private static final int TICK_CARDINAL = 20;

    /** The fixed centre tick - his longest. */
    private static final int TICK_CENTER = 26;

    /** The top of the N E S W letters, under the ticks. */
    private static final float LETTER_TOP = 138.0F;

    /** [stated] red - his art's red. */
    private static final int RED = 0xE80C13;

    /** [stated] green in EM vision - the EM shader's entity green, vec3(0.0, 1.0, 0.2). */
    private static final int EM_GREEN = 0x00FF33;

    // ---- the pitch gauge ----
    /** His mid tick - looking level. */
    private static final float GAUGE_LEVEL = 452.0F;

    /** How far the chevron moves from level to straight up or down, concept px - within the bracket. */
    private static final float GAUGE_RANGE = 125.0F;

    /** The chevron texture's middle, from its top. */
    private static final float CHEVRON_MIDDLE = 20.0F;

    // ---- the honeycomb ----
    private static final float HEX_TOP = 110.0F;

    private static final float HEX_BOTTOM = 822.0F;

    /** The first tile's top: his pattern repeats every 57 px, and 139 - 57 lines it up with his first row. */
    private static final float HEX_FIRST_TILE = 82.0F;

    private static final float BRACKET_TOP = 296.0F;

    private static final float BRACKET_BOTTOM = 594.0F;

    /** Inside each bracket only the cells on the edge side of its line are drawn: left of x 19, right of x 1651. */
    private static final float BRACKET_LINE_LEFT = 19.0F;

    private static final float BRACKET_LINE_RIGHT = 1651.0F;

    // ---- the caster readout, kept clear of the frame ----
    /** Inside the honeycomb. */
    private static final float READOUT_EDGE = 75.0F;

    /** Above the corner slashes (their top). */
    private static final float READOUT_FLOOR = 846.0F;

    /** [stated] the predMaskHud game rule, as the server last sent it - on until told otherwise. */
    private static volatile boolean enabled = true;

    private MaskHud() {
        throw new UnsupportedOperationException();
    }

    /**
     * The server's predMaskHud game rule.
     *
     * @param on whether the mask HUD is on in this world
     */
    public static void setEnabled(boolean on) {
        enabled = on;
    }

    /**
     * {@return whether the mask HUD is drawn this frame} The game rule on, the jungle predator helmet worn, first
     * person from the player's own eyes, the HUD not hidden with F1, and not a spectator.
     *
     * @param minecraft the client
     */
    public static boolean isShowing(Minecraft minecraft) {
        Player player = minecraft.player;

        return enabled && player != null && minecraft.level != null && !minecraft.options.hideGui
            && minecraft.options.getCameraType().isFirstPerson() && minecraft.getCameraEntity() == player && !player.isSpectator()
            && ShoulderCaster.wearsMask(player);
    }

    /**
     * {@return how much smaller than the concept the frame is drawn on this screen, 1 at most} The concept is 523 x 295
     * GUI pixels; a smaller GUI gets everything scaled down to fit, a larger one keeps the concept's size and longer
     * runs.
     */
    private static float scale(int guiWidth, int guiHeight) {
        return Math.min(1.0F, Math.min(guiWidth / (CONCEPT_WIDTH / CONCEPT_PER_GUI), guiHeight / (CONCEPT_HEIGHT / CONCEPT_PER_GUI)));
    }

    /** {@return GUI pixels per concept pixel on this screen} */
    private static float k(int guiWidth, int guiHeight) {
        return scale(guiWidth, guiHeight) / CONCEPT_PER_GUI;
    }

    /**
     * {@return how far down the boss bars are pushed so they sit under the compass, GUI px; 0 when the HUD is not
     * shown} Vanilla draws a boss bar's name at y 3; the compass letters end at {@link #LETTER_TOP} plus a line of
     * text.
     *
     * @param minecraft the client
     */
    public static int bossBarPush(Minecraft minecraft) {
        if (!isShowing(minecraft)) {
            return 0;
        }

        var window = minecraft.getWindow();
        var k = k(window.getGuiScaledWidth(), window.getGuiScaledHeight());
        return Mth.ceil(LETTER_TOP * k + minecraft.font.lineHeight + 2 - 3);
    }

    /**
     * {@return the HUD's colour this frame, 0xRRGGBB} Red, or green while EM vision is on.
     */
    public static int color() {
        return PredatorVisionAccessor.currentVisionMode() == PredatorVisionMode.ELECTROMAGNETIC ? EM_GREEN : RED;
    }

    /** {@return the shoulder caster readout's right edge while the HUD shows - inside the honeycomb} */
    public static int readoutRight(int guiWidth, int guiHeight) {
        return Mth.floor(guiWidth - READOUT_EDGE * k(guiWidth, guiHeight));
    }

    /** {@return the shoulder caster readout's bottom while the HUD shows - above the corner slashes} */
    public static int readoutBottom(int guiWidth, int guiHeight) {
        return Mth.floor(guiHeight - (CONCEPT_HEIGHT - READOUT_FLOOR) * k(guiWidth, guiHeight)) - 3;
    }

    /**
     * Draws the frame, if it is showing. Called first in the HUD.
     *
     * @param graphics     the GUI
     * @param deltaTracker the frame's timing
     */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        var minecraft = Minecraft.getInstance();

        if (!isShowing(minecraft)) {
            return;
        }

        var player = minecraft.player;
        var partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        var frame = new Frame(graphics.guiWidth(), graphics.guiHeight());

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        // The textures are white: this is what colours them.
        var rgb = color();
        var red = (rgb >> 16 & 0xFF) / 255.0F;
        var green = (rgb >> 8 & 0xFF) / 255.0F;
        var blue = (rgb & 0xFF) / 255.0F;
        graphics.setColor(red, green, blue, 1.0F);
        frame.tint(red, green, blue);

        // The top: the corners, the runs in to the emblem, the emblem.
        frame.draw(graphics, TOP_LEFT, frame.left(TOP_LEFT.x()), frame.top(TOP_LEFT.y()));
        frame.draw(graphics, TOP_RIGHT, frame.right(TOP_RIGHT.x()), frame.top(TOP_RIGHT.y()));
        frame.stretch(
            graphics,
            TOP_RUN_LEFT,
            frame.left(TOP_LEFT.x() + TOP_LEFT.width()),
            frame.center(EMBLEM.x()),
            frame.top(TOP_RUN_LEFT.y())
        );
        frame.stretch(
            graphics,
            TOP_RUN_RIGHT,
            frame.center(EMBLEM.x() + EMBLEM.width()),
            frame.right(TOP_RIGHT.x()),
            frame.top(TOP_RUN_RIGHT.y())
        );
        frame.draw(graphics, EMBLEM, frame.center(EMBLEM.x()), frame.top(EMBLEM.y()));

        // The sides: honeycomb, brackets, and the pitch chevrons.
        honeycomb(graphics, frame);
        frame.draw(graphics, BRACKET_LEFT, frame.left(BRACKET_LEFT.x()), frame.middle(BRACKET_LEFT.y()));
        frame.draw(graphics, BRACKET_RIGHT, frame.right(BRACKET_RIGHT.x()), frame.middle(BRACKET_RIGHT.y()));
        var pitch = Mth.clamp(player.getViewXRot(partialTick), -90.0F, 90.0F) / 90.0F * GAUGE_RANGE;
        var chevronY = GAUGE_LEVEL - CHEVRON_MIDDLE + pitch;
        // The chevron's base sits just inside each bracket line: its texture is moved 15 px towards the edge.
        frame.draw(graphics, CHEVRON_LEFT, frame.left(CHEVRON_LEFT.x() - 15.0F), frame.middle(chevronY));
        frame.draw(graphics, CHEVRON_RIGHT, frame.right(CHEVRON_RIGHT.x() + 15.0F), frame.middle(chevronY));

        // The bottom: the corners, the steps down beside the hotbar, and the runs between.
        frame.draw(graphics, BOTTOM_LEFT, frame.left(BOTTOM_LEFT.x()), frame.bottom(BOTTOM_LEFT.y()));
        frame.draw(graphics, BOTTOM_RIGHT, frame.right(BOTTOM_RIGHT.x()), frame.bottom(BOTTOM_RIGHT.y()));
        frame.draw(graphics, BOTTOM_STEP_LEFT, frame.hotbarLeft(BOTTOM_STEP_LEFT.x()), frame.bottom(BOTTOM_STEP_LEFT.y()));
        frame.draw(graphics, BOTTOM_STEP_RIGHT, frame.hotbarRight(BOTTOM_STEP_RIGHT.x()), frame.bottom(BOTTOM_STEP_RIGHT.y()));
        frame.stretch(
            graphics,
            BOTTOM_RUN_LEFT,
            frame.left(BOTTOM_LEFT.x() + BOTTOM_LEFT.width()),
            frame.hotbarLeft(BOTTOM_STEP_LEFT.x()),
            frame.bottom(BOTTOM_RUN_LEFT.y())
        );
        frame.stretch(
            graphics,
            BOTTOM_RUN_RIGHT,
            frame.hotbarRight(BOTTOM_STEP_RIGHT.x() + BOTTOM_STEP_RIGHT.width()),
            frame.right(BOTTOM_RIGHT.x()),
            frame.bottom(BOTTOM_RUN_RIGHT.y())
        );

        // The triangle round the crosshair: his "+" on the screen's centre.
        frame.draw(
            graphics,
            TRIANGLE,
            frame.center(TRIANGLE.x()),
            graphics.guiHeight() / 2.0F + (TRIANGLE.y() - TRIANGLE_CENTER_Y) * frame.k
        );

        compass(graphics, frame, minecraft, Mth.wrapDegrees(player.getViewYRot(partialTick)) + 180.0F, rgb, red, green, blue);

        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    /** The honeycomb down both sides, cut back to the edge side of each bracket's line inside the bracket. */
    private static void honeycomb(GuiGraphics graphics, Frame frame) {
        var top = Mth.floor(frame.top(HEX_TOP));
        var bottom = Mth.ceil(frame.bottom(HEX_BOTTOM));
        var bracketTop = Mth.floor(frame.middle(BRACKET_TOP));
        var bracketBottom = Mth.ceil(frame.middle(BRACKET_BOTTOM));

        var leftOuter = Mth.ceil(frame.left(HEX_LEFT.x() + HEX_LEFT.width()));
        var leftInner = Mth.floor(frame.left(BRACKET_LINE_LEFT));
        var rightOuter = Mth.floor(frame.right(HEX_RIGHT.x()));
        var rightInner = Mth.ceil(frame.right(BRACKET_LINE_RIGHT));
        var width = graphics.guiWidth();

        hexBand(graphics, frame, HEX_LEFT, true, 0, top, leftOuter, bracketTop, bottom);
        hexBand(graphics, frame, HEX_LEFT, true, 0, bracketTop, leftInner, bracketBottom, bottom);
        hexBand(graphics, frame, HEX_LEFT, true, 0, bracketBottom, leftOuter, bottom, bottom);
        hexBand(graphics, frame, HEX_RIGHT, false, rightOuter, top, width, bracketTop, bottom);
        hexBand(graphics, frame, HEX_RIGHT, false, rightInner, bracketTop, width, bracketBottom, bottom);
        hexBand(graphics, frame, HEX_RIGHT, false, rightOuter, bracketBottom, width, bottom, bottom);
    }

    /** The honeycomb tile repeated down one side, cut to one band of the screen. */
    private static void hexBand(GuiGraphics graphics, Frame frame, Piece tile, boolean left, int x0, int y0, int x1, int y1, int bottom) {
        if (x1 <= x0 || y1 <= y0) {
            return;
        }

        graphics.enableScissor(x0, y0, x1, y1);
        var x = left ? frame.left(tile.x()) : frame.right(tile.x());

        for (var tileTop = HEX_FIRST_TILE; frame.top(tileTop) < bottom; tileTop += tile.height()) {
            frame.draw(graphics, tile, x, frame.top(tileTop));
        }

        graphics.disableScissor();
    }

    /**
     * The compass: ticks every 5 degrees (longer every 15, longest on N E S W) sliding under the fixed centre tick,
     * fading out towards the ends, with the N E S W letters under them.
     *
     * @param heading the way the player faces, 0 north, 90 east
     * @param rgb     the HUD colour, and its red, green and blue as 0 to 1
     */
    private static void compass(
        GuiGraphics graphics,
        Frame frame,
        Minecraft minecraft,
        float heading,
        int rgb,
        float red,
        float green,
        float blue
    ) {
        var first = Mth.floor((heading - 50.0F) / 5.0F) * 5;
        var last = Mth.ceil((heading + 50.0F) / 5.0F) * 5;
        var font = minecraft.font;

        for (var degree = first; degree <= last; degree += 5) {
            var offset = (degree - heading) * COMPASS_PX_PER_DEGREE;

            if (Math.abs(offset) > COMPASS_HALF) {
                continue;
            }

            var fade = 1.0F - Mth.clamp((Math.abs(offset) - COMPASS_FADE_START) / (COMPASS_HALF - COMPASS_FADE_START), 0.0F, 1.0F);

            if (fade <= 0.02F) {
                continue;
            }

            var bearing = Math.floorMod(degree, 360);
            var length = bearing % 90 == 0 ? TICK_CARDINAL : bearing % 15 == 0 ? TICK_FIFTEEN : TICK_MINOR;
            var x = CONCEPT_CENTER_X + offset;

            graphics.setColor(red, green, blue, fade);
            tick(graphics, frame, x, length);

            var letter = switch (bearing) {
                case 0 -> "N";
                case 90 -> "E";
                case 180 -> "S";
                case 270 -> "W";
                default -> null;
            };

            if (letter != null) {
                graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                // ⚠ The font takes an alpha of almost nothing as fully opaque - 8 is the floor here.
                var alpha = Math.max(8, Math.round(fade * 255.0F));
                graphics.pose().pushPose();
                graphics.pose().translate(frame.center(x) - font.width(letter) / 2.0F, frame.top(LETTER_TOP), 0.0F);
                graphics.drawString(font, letter, 0, 0, alpha << 24 | rgb, true);
                graphics.pose().popPose();
                RenderSystem.enableBlend();
            }
        }

        graphics.setColor(red, green, blue, 1.0F);
        tick(graphics, frame, CONCEPT_CENTER_X, TICK_CENTER);
    }

    /**
     * One tick of the given length (concept px), its line centred on {@code x}: top cap, stretched middle, bottom cap.
     */
    private static void tick(GuiGraphics graphics, Frame frame, float x, int length) {
        // The caps each hold 6 px of the line; the middle row of the texture is stretched to make up the rest.
        var middle = Math.max(0, length - 12);
        var width = TICK.width();
        var gx = frame.center(x - TICK_LINE_X);
        var gy = frame.top(TICK_TOP);

        graphics.pose().pushPose();
        graphics.pose().translate(gx, gy, 0.0F);
        graphics.pose().scale(frame.k, frame.k, 1.0F);
        graphics.blit(TICK.texture(), 0, 0, width, TICK_CAP_TOP, 0.0F, 0.0F, width, TICK_CAP_TOP, width, TICK.height());

        if (middle > 0) {
            graphics.blit(TICK.texture(), 0, TICK_CAP_TOP, width, middle, 0.0F, TICK_CAP_TOP, width, 1, width, TICK.height());
        }

        graphics.blit(
            TICK.texture(),
            0,
            TICK_CAP_TOP + middle,
            width,
            TICK_CAP_BOTTOM,
            0.0F,
            TICK.height() - TICK_CAP_BOTTOM,
            width,
            TICK_CAP_BOTTOM,
            width,
            TICK.height()
        );
        graphics.pose().popPose();
    }

    /** The screen's frame: concept px to GUI px, pinned to each edge, the centre or the hotbar. */
    private static final class Frame {

        private final float width;

        private final float height;

        private final float halfWidth;

        /** GUI px per concept px. */
        private final float k;

        /**
         * 🚨 Nov 23 BUG FIX - a player's frame was red along the top and GREY everywhere else. The colour was set once,
         * before the first piece, and trusted to last. It does not: the honeycomb is the first thing drawn after the
         * top, and it cuts its bands with a scissor, which FLUSHES whatever the GUI has batched. Anything batched by
         * another HUD element that resets the shader colour as it draws leaves it white, and every piece after that
         * came out untinted (the textures are white). So each piece now sets the colour itself, just before it draws.
         */
        private float red = 1.0F;

        private float green = 1.0F;

        private float blue = 1.0F;

        void tint(float red, float green, float blue) {
            this.red = red;
            this.green = green;
            this.blue = blue;
        }

        private Frame(int guiWidth, int guiHeight) {
            this.width = guiWidth;
            this.height = guiHeight;
            this.halfWidth = guiWidth / 2;
            this.k = k(guiWidth, guiHeight);
        }

        float left(float x) {
            return x * k;
        }

        float right(float x) {
            return width - (CONCEPT_WIDTH - x) * k;
        }

        float center(float x) {
            return width / 2.0F + (x - CONCEPT_CENTER_X) * k;
        }

        float top(float y) {
            return y * k;
        }

        float bottom(float y) {
            return height - (CONCEPT_HEIGHT - y) * k;
        }

        float middle(float y) {
            return height / 2.0F + (y - CONCEPT_CENTER_Y) * k;
        }

        /** Pinned to the hotbar's left edge, which vanilla puts at guiWidth / 2 - 91 whatever the scale. */
        float hotbarLeft(float x) {
            return halfWidth - 91.0F + (x - HOTBAR_LEFT) * k;
        }

        float hotbarRight(float x) {
            return halfWidth + 91.0F + (x - HOTBAR_RIGHT) * k;
        }

        /** A piece at its own size, its top-left at (gx, gy) in GUI px. */
        void draw(GuiGraphics graphics, Piece piece, float gx, float gy) {
            graphics.pose().pushPose();
            graphics.pose().translate(gx, gy, 0.0F);
            graphics.pose().scale(k, k, 1.0F);
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(red, green, blue, 1.0F);
            graphics.blit(
                piece.texture(),
                0,
                0,
                piece.width(),
                piece.height(),
                0.0F,
                0.0F,
                piece.width(),
                piece.height(),
                piece.width(),
                piece.height()
            );
            graphics.pose().popPose();
        }

        /** A thin slice of line stretched from gx0 to gx1 (GUI px), its top at gy. Nothing if the gap has closed. */
        void stretch(GuiGraphics graphics, Piece slice, float gx0, float gx1, float gy) {
            var length = Math.round((gx1 - gx0) / k);

            if (length <= 0) {
                return;
            }

            graphics.pose().pushPose();
            graphics.pose().translate(gx0, gy, 0.0F);
            graphics.pose().scale(k, k, 1.0F);
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(red, green, blue, 1.0F);
            graphics.blit(
                slice.texture(),
                0,
                0,
                length,
                slice.height(),
                0.0F,
                0.0F,
                slice.width(),
                slice.height(),
                slice.width(),
                slice.height()
            );
            graphics.pose().popPose();
        }
    }
}
