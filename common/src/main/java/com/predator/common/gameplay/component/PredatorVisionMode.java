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
 * Vision mode stored on a predator helmet, stepped by the keybind through {@link #cycleNext()}. Each non-regular mode
 * has a {@link #visibleTag()} and optionally a {@link #hotTag()}. The effect reads the worn helmet each frame, so
 * taking it off turns the vision off and the stored mode resumes on re-equip.
 */
public enum PredatorVisionMode {

    /** No shader effect. Default for newly-crafted helmets. */
    REGULAR(null, null),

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

    public PredatorVisionMode cycleNext() {
        var values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static final Codec<PredatorVisionMode> CODEC = Codec.STRING.xmap(
        PredatorVisionMode::valueOf,
        PredatorVisionMode::name
    );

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
