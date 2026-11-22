package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 18 - a shoulder caster's state, to everyone tracking the shooter: whether it is charging (for the hold loop) and
 * what it is aimed at (for the lasers and the three dots every other player sees).
 *
 * @param entityId    the shooter
 * @param charging    whether the button is held
 * @param chargeTicks how long a full charge takes on this caster - when the hold loop starts
 * @param targetId    the target, or -1
 * @param locked      whether the lock has closed
 */
public record S2CShoulderCasterPayload(
    int entityId,
    boolean charging,
    int chargeTicks,
    int targetId,
    boolean locked
) implements CustomPacketPayload {

    /** The payload's id. */
    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("shoulder_caster_state");

    /** The payload's type. */
    public static final Type<S2CShoulderCasterPayload> TYPE = new Type<>(PAYLOAD_ID);

    /** The wire format. */
    public static final StreamCodec<S2CShoulderCasterPayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT,
        S2CShoulderCasterPayload::entityId,
        StreamCodecs.BOOLEAN,
        S2CShoulderCasterPayload::charging,
        StreamCodecs.VAR_INT,
        S2CShoulderCasterPayload::chargeTicks,
        StreamCodecs.VAR_INT,
        S2CShoulderCasterPayload::targetId,
        StreamCodecs.BOOLEAN,
        S2CShoulderCasterPayload::locked,
        S2CShoulderCasterPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
