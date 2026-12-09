package com.predator.common.gameplay.arena;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/** An altar's stage: unlit, choosing its border (right brazier orange), or a complete arena (both green). */
public enum ArenaStage implements StringRepresentable {

    IDLE,
    SELECTING,
    COMPLETE;

    @Override
    public @NotNull String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
