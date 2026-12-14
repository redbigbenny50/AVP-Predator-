package com.predator.common.gameplay.item.combistick;

import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.schema.StreamCodecSchema;
import com.mojang.serialization.Codec;
import org.jetbrains.annotations.NotNull;

/**
 * Whether a combi stick is collapsed, extending, extended or collapsing. The transient states give the open and close
 * clips somewhere to live and stop an attack starting mid-extension.
 */
public enum CombiStickState {

    /** Folded to a baton; the only state it can be put away in. */
    COLLAPSED,

    /** Playing {@code combi.open}. Attacks are refused: the blades are not out yet. */
    OPENING,

    /** Extended and holding {@code combi.loop}. */
    EXTENDED,

    /** Playing {@code combi.close}. */
    CLOSING;

    public boolean canAttack() {
        return this == EXTENDED;
    }

    /**
     * Same codec pattern as {@code PredatorVisionMode}: a string on disk so reordering the enum can't reinterpret saved
     * sticks, an ordinal on the wire because both sides run the same build.
     */
    public static final Codec<CombiStickState> CODEC = Codec.STRING.xmap(
        name -> {
            // An unknown saved name (renamed or removed later, or edited data) reads as COLLAPSED instead of failing.
            for (var value : CombiStickState.values()) {
                if (value.name().equals(name)) {
                    return value;
                }
            }

            return COLLAPSED;
        },
        CombiStickState::name
    );

    public static final StreamCodec<CombiStickState> STREAM_CODEC = new StreamCodec<>() {

        @Override
        public @NotNull <T> CombiStickState decode(@NotNull StreamCodecSchema<T> schema, @NotNull T input) {
            var ordinal = schema.readVarInt(input);
            var values = CombiStickState.values();

            if (ordinal < 0 || ordinal >= values.length) {
                throw new IllegalArgumentException("Invalid CombiStickState ordinal: " + ordinal);
            }

            return values[ordinal];
        }

        @Override
        public <T> void encode(@NotNull StreamCodecSchema<T> schema, @NotNull T input, @NotNull CombiStickState value) {
            schema.writeVarInt(input, value.ordinal());
        }
    };
}
