package com.predator.common.gameplay.component;

import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.schema.StreamCodecSchema;
import com.mojang.serialization.Codec;
import com.predator.common.registry.tag.PredatorEntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Vision mode stored on a predator helmet, stepped by the keybind through {@link #cycleNext()}. Every mode but regular
 * runs the vision post effect (so every switch plays the wipe). Thermal and EM also sort entities
 * ({@link #classifiesEntities()}), each with a {@link #visibleTag()} and optionally a {@link #hotTag()}; night vision
 * only brightens and tints. Saved by name, so adding a mode never changes a helmet's stored mode. The effect reads the
 * worn helmet each frame, so taking it off turns the vision off and the stored mode resumes on re-equip.
 */
public enum PredatorVisionMode {

    /** No shader effect. Default for newly-crafted helmets. */
    REGULAR(null, null),

    /**
     * Night vision: vanilla night vision's brightness (no potion effect) under a light green tint, with light sources
     * showing bright white but never glaring. No entity classification, and cloaks still hide, as with the bare eye.
     */
    NIGHT(null, null),

    /** Thermal-vision post-effect. Visible: warm-blooded biology. Hot: fire creatures, lava-dwellers. */
    THERMAL(PredatorEntityTypeTags.THERMAL_VISIBLE, PredatorEntityTypeTags.THERMAL_HOT),

    /** Electromagnetic-vision post-effect. Entities are either EM-visible or not; there is no hot tag. */
    ELECTROMAGNETIC(PredatorEntityTypeTags.EM_VISIBLE, null);

    private final @Nullable TagKey<EntityType<?>> visibleTag;

    private final @Nullable TagKey<EntityType<?>> hotTag;

    PredatorVisionMode(@Nullable TagKey<EntityType<?>> visibleTag, @Nullable TagKey<EntityType<?>> hotTag) {
        this.visibleTag = visibleTag;
        this.hotTag = hotTag;
    }

    /** @return the entity-type tag whose members are rendered in this mode, or {@code null} for {@link #REGULAR}. */
    public @Nullable TagKey<EntityType<?>> visibleTag() {
        return visibleTag;
    }

    /** @return the entity-type tag whose members are floored at max block-light in this mode, or {@code null}. */
    public @Nullable TagKey<EntityType<?>> hotTag() {
        return hotTag;
    }

    /** Whether this mode runs the vision post effect: every mode but regular. */
    public boolean usesVisionShader() {
        return this != REGULAR;
    }

    /**
     * Whether this mode sorts entities into visible and background (thermal and EM), which also turns on the entity
     * mask passes and lets the mode see past a cloak. Night vision doesn't.
     */
    public boolean classifiesEntities() {
        return this == THERMAL || this == ELECTROMAGNETIC;
    }

    /**
     * The mode number the vision shader expects: 0 regular, 1 thermal, 2 EM, 3 night. Not the ordinal, since night
     * vision sits second in the cycle.
     */
    public int shaderIndex() {
        return switch (this) {
            case REGULAR -> 0;
            case THERMAL -> 1;
            case ELECTROMAGNETIC -> 2;
            case NIGHT -> 3;
        };
    }

    public PredatorVisionMode cycleNext() {
        var values = values();
        return values[(ordinal() + 1) % values.length];
    }

    /** An unknown saved name (a mode renamed or removed later, or edited data) reads as regular instead of failing. */
    public static final Codec<PredatorVisionMode> CODEC = Codec.STRING.xmap(
        PredatorVisionMode::byNameOrRegular,
        PredatorVisionMode::name
    );

    private static PredatorVisionMode byNameOrRegular(String name) {
        for (var mode : values()) {
            if (mode.name().equals(name)) {
                return mode;
            }
        }

        return REGULAR;
    }

    public static final StreamCodec<PredatorVisionMode> STREAM_CODEC = new StreamCodec<>() {

        @Override
        public @NotNull <T> PredatorVisionMode decode(@NotNull StreamCodecSchema<T> streamCodecSchema, @NotNull T input) {
            var ordinal = streamCodecSchema.readVarInt(input);
            var values = PredatorVisionMode.values();

            if (ordinal < 0 || ordinal >= values.length) {
                throw new IllegalArgumentException("Invalid PredatorVisionMode ordinal: " + ordinal);
            }

            return values[ordinal];
        }

        @Override
        public <T> void encode(@NotNull StreamCodecSchema<T> streamCodecSchema, @NotNull T input, @NotNull PredatorVisionMode value) {
            streamCodecSchema.writeVarInt(input, value.ordinal());
        }
    };
}
