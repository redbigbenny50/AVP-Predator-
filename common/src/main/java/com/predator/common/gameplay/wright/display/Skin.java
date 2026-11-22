package com.predator.common.gameplay.wright.display;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * The twelve skin displays, each drawn from the mob's OWN vanilla texture (so resource packs change them too): the body
 * skin stretched across the frame, and the head (with its nose or snout where the mob has one) mounted at the top.
 * <p>
 * Regions are pixel rectangles {u0, v0, u1, v1} in the mob's texture, read from vanilla's model layouts and checked
 * against the textures. Frame size is in blocks: worthy hunts 2x2 or 1x2 tall, hides 2x1 wide, small mobs 1x1.
 * <p>
 * Each skin also carries its head depth in pixels, and how far its nose or snout sticks out in pixels (0 = none).
 */
public enum Skin {

    POLAR_BEAR(
        "polar_bear", "Polar Bear Skin", "BEAR SKIN", "bear/polarbear", 128, 64, 2, 2, new int[] { 11, 30, 25, 44 }, new int[] {
            7,
            7,
            14,
            14 }, new int[] { 0, 7, 7, 14 }, new int[] { 7, 0, 14, 7 }, 5, new int[] { 3, 47, 8, 50 }, new int[] {
                0,
                47,
                3,
                50 }, new int[] { 3, 44, 8, 47 }, 3
    ),
    RAVAGER(
        "ravager", "Ravager Skin", "RAVAGER SKIN", "illager/ravager", 128, 128, 2, 2, new int[] { 14, 72, 34, 92 }, new int[] {
            16,
            16,
            32,
            36 }, new int[] { 0, 16, 16, 36 }, new int[] { 16, 0, 32, 16 }, 6, null, null, null, 0
    ),
    GUARDIAN(
        "guardian", "Guardian Skin", "GUARDIAN SKIN", "guardian", 64, 64, 2, 2, new int[] {
            16,
            16,
            28,
            28 }, null, null, null, 0, null, null, null, 0
    ),
    PILLAGER(
        "pillager", "Pillager Skin", "PILLAGER SKIN", "illager/pillager", 64, 64, 1, 2, new int[] { 22, 26, 30, 38 }, new int[] {
            8,
            8,
            16,
            18 }, new int[] { 0, 8, 8, 18 }, new int[] { 8, 0, 16, 8 }, 4, new int[] { 26, 2, 28, 6 }, new int[] {
                24,
                2,
                26,
                6 }, new int[] { 26, 0, 28, 2 }, 2
    ),
    PIGLIN(
        "piglin", "Piglin Skin", "PIGLIN SKIN", "piglin/piglin", 64, 64, 1, 2, new int[] { 20, 20, 28, 32 }, new int[] {
            8,
            8,
            18,
            16 }, new int[] { 0, 8, 8, 16 }, new int[] { 8, 0, 18, 8 }, 4, new int[] { 32, 2, 36, 6 }, new int[] {
                31,
                2,
                32,
                6 }, new int[] { 32, 1, 36, 2 }, 1
    ),
    PIGLIN_BRUTE(
        "piglin_brute", "Piglin Brute Skin", "BRUTE SKIN", "piglin/piglin_brute", 64, 64, 1, 2, new int[] { 20, 20, 28, 32 }, new int[] {
            8,
            8,
            18,
            16 }, new int[] { 0, 8, 8, 16 }, new int[] { 8, 0, 18, 8 }, 4, new int[] { 32, 2, 36, 6 }, new int[] {
                31,
                2,
                32,
                6 }, new int[] { 32, 1, 36, 2 }, 1
    ),
    ENDERMAN(
        "enderman", "Enderman Skin", "ENDERMAN SKIN", "enderman/enderman", 64, 32, 1, 2, new int[] { 36, 20, 44, 32 }, new int[] {
            8,
            8,
            16,
            16 }, new int[] { 0, 8, 8, 16 }, new int[] { 8, 0, 16, 8 }, 4, null, null, null, 0
    ),
    COW(
        "cow", "Cow Hide", "COW HIDE", "cow/cow", 64, 32, 2, 1, new int[] { 28, 14, 40, 32 }, new int[] { 6, 6, 14, 14 }, new int[] {
            0,
            6,
            6,
            14 }, new int[] { 6, 0, 14, 6 }, 4, null, null, null, 0
    ),
    MOOSHROOM(
        "mooshroom", "Mooshroom Hide", "MOOSHROOM HIDE", "cow/red_mooshroom", 64, 32, 2, 1, new int[] { 28, 14, 40, 32 }, new int[] {
            6,
            6,
            14,
            14 }, new int[] { 0, 6, 6, 14 }, new int[] { 6, 0, 14, 6 }, 4, null, null, null, 0
    ),
    PIG(
        "pig", "Pig Hide", "PIG HIDE", "pig/pig", 64, 32, 2, 1, new int[] { 36, 16, 46, 32 }, new int[] { 8, 8, 16, 16 }, new int[] {
            0,
            8,
            8,
            16 }, new int[] { 8, 0, 16, 8 }, 4, new int[] { 17, 17, 21, 20 }, new int[] { 16, 17, 17, 20 }, new int[] { 17, 16, 21, 17 }, 1
    ),
    FOX(
        "fox", "Fox Hide", "FOX HIDE", "fox/fox", 48, 32, 1, 1, new int[] { 30, 21, 36, 32 }, new int[] { 7, 11, 15, 17 }, new int[] {
            1,
            11,
            7,
            17 }, new int[] { 7, 5, 15, 11 }, 3, new int[] { 9, 21, 13, 23 }, new int[] { 6, 21, 9, 23 }, new int[] { 9, 18, 13, 21 }, 3
    ),
    RABBIT(
        "rabbit", "Rabbit Hide", "RABBIT HIDE", "rabbit/brown", 64, 32, 1, 1, new int[] { 10, 0, 16, 10 }, new int[] {
            37,
            5,
            42,
            9 }, new int[] { 32, 5, 37, 9 }, new int[] { 37, 0, 42, 5 }, 3, null, null, null, 0
    );

    private final String id;

    private final String displayName;

    private final String label;

    private final ResourceLocation texture;

    private final int texWidth;

    private final int texHeight;

    private final int width;

    private final int height;

    private final int[] body;

    private final int @Nullable [] headFront;

    private final int @Nullable [] headSide;

    private final int @Nullable [] headTop;

    private final int depth;

    private final int @Nullable [] noseFront;

    private final int @Nullable [] noseSide;

    private final int @Nullable [] noseTop;

    private final int noseDepth;

    Skin(
        String id,
        String displayName,
        String label,
        String texture,
        int texWidth,
        int texHeight,
        int width,
        int height,
        int[] body,
        int @Nullable [] headFront,
        int @Nullable [] headSide,
        int @Nullable [] headTop,
        int depth,
        int @Nullable [] noseFront,
        int @Nullable [] noseSide,
        int @Nullable [] noseTop,
        int noseDepth
    ) {
        this.id = id;
        this.displayName = displayName;
        this.label = label;
        this.texture = ResourceLocation.withDefaultNamespace("textures/entity/" + texture + ".png");
        this.texWidth = texWidth;
        this.texHeight = texHeight;
        this.width = width;
        this.height = height;
        this.body = body;
        this.headFront = headFront;
        this.headSide = headSide;
        this.headTop = headTop;
        this.depth = depth;
        this.noseFront = noseFront;
        this.noseSide = noseSide;
        this.noseTop = noseTop;
        this.noseDepth = noseDepth;
    }

    public String id() {
        return id;
    }

    public String blockId() {
        return id + "_skin_display";
    }

    public String displayName() {
        return displayName;
    }

    /** The Wright Table's short upper-case name. */
    public String label() {
        return label;
    }

    public ResourceLocation texture() {
        return texture;
    }

    public int texWidth() {
        return texWidth;
    }

    public int texHeight() {
        return texHeight;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public int[] body() {
        return body;
    }

    public int @Nullable [] headFront() {
        return headFront;
    }

    public int @Nullable [] headSide() {
        return headSide;
    }

    public int @Nullable [] headTop() {
        return headTop;
    }

    public int depth() {
        return depth;
    }

    public int @Nullable [] noseFront() {
        return noseFront;
    }

    public int @Nullable [] noseSide() {
        return noseSide;
    }

    public int @Nullable [] noseTop() {
        return noseTop;
    }

    public int noseDepth() {
        return noseDepth;
    }

    public String footprint() {
        return width + "X" + height;
    }
}
