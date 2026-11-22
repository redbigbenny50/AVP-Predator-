package com.predator.common.gameplay.arena;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/** Nov 8 - a boundary totem's eyes and candle: dark, orange while chosen, green once the arena is complete. */
public enum TotemGlow implements StringRepresentable {

    UNLIT,
    ORANGE,
    GREEN;

    @Override
    public @NotNull String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
