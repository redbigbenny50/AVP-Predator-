package com.predator.common.gameplay.wright.piece;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** Nov 8 - a dyeable furniture piece's colour: its natural look, or one of the 16 dyes. */
public enum PieceColor implements StringRepresentable {

    NATURAL(null),
    WHITE(DyeColor.WHITE),
    ORANGE(DyeColor.ORANGE),
    MAGENTA(DyeColor.MAGENTA),
    LIGHT_BLUE(DyeColor.LIGHT_BLUE),
    YELLOW(DyeColor.YELLOW),
    LIME(DyeColor.LIME),
    PINK(DyeColor.PINK),
    GRAY(DyeColor.GRAY),
    LIGHT_GRAY(DyeColor.LIGHT_GRAY),
    CYAN(DyeColor.CYAN),
    PURPLE(DyeColor.PURPLE),
    BLUE(DyeColor.BLUE),
    BROWN(DyeColor.BROWN),
    GREEN(DyeColor.GREEN),
    RED(DyeColor.RED),
    BLACK(DyeColor.BLACK);

    private final @Nullable DyeColor dye;

    PieceColor(@Nullable DyeColor dye) {
        this.dye = dye;
    }

    public @Nullable DyeColor dye() {
        return dye;
    }

    public static PieceColor of(DyeColor dye) {
        for (var color : values()) {
            if (color.dye == dye) {
                return color;
            }
        }

        return NATURAL;
    }

    @Override
    public @NotNull String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
