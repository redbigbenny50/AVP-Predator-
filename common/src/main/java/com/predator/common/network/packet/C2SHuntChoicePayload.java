package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 29 - a choice from the faction hub's hunt box: {@link #TOGGLE_AUTO} turns the full-moon hunts off or on,
 * {@link #CHALLENGE} issues the challenge {@code choice} (see HuntChallenges.CHOICES). The server checks everything.
 */
public record C2SHuntChoicePayload(
    int action,
    int choice
) implements CustomPacketPayload {

    public static final int TOGGLE_AUTO = 0;

    public static final int CHALLENGE = 1;

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("hunt_choice");

    public static final Type<C2SHuntChoicePayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<C2SHuntChoicePayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT,
        C2SHuntChoicePayload::action,
        StreamCodecs.VAR_INT,
        C2SHuntChoicePayload::choice,
        C2SHuntChoicePayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
