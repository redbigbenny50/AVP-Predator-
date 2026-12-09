package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Sent every few ticks for each counting self-destruct to nearby players. The client starts the 20-second laugh on the
 * first and keeps it on the gauntlet; when they stop arriving (disarmed, rule off, detonated) it fades out.
 *
 * @param id           the countdown's id, so two gauntlets counting at once each get their own laugh
 * @param elapsedTicks ticks since the countdown started; a client that only hears about it late does not start the
 *                     laugh from the beginning out of sync with the panels
 */
public record S2CDestructLaughPayload(
    UUID id,
    double x,
    double y,
    double z,
    int elapsedTicks
) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("destruct_laugh");

    public static final Type<S2CDestructLaughPayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<S2CDestructLaughPayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.UUID,
        S2CDestructLaughPayload::id,
        StreamCodecs.DOUBLE,
        S2CDestructLaughPayload::x,
        StreamCodecs.DOUBLE,
        S2CDestructLaughPayload::y,
        StreamCodecs.DOUBLE,
        S2CDestructLaughPayload::z,
        StreamCodecs.VAR_INT,
        S2CDestructLaughPayload::elapsedTicks,
        S2CDestructLaughPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
