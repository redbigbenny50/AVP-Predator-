package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * An entity's remaining mud duration for every client tracking it; zero means no mud. Vanilla never sends mob effects
 * to trackers. Sent every {@link com.predator.common.gameplay.effect.PredatorMud#SYNC_INTERVAL_TICKS} ticks; the client
 * stores an expiry time, so the drift is invisible.
 */
public record S2CMudStatePayload(
    int entityId,
    int remainingTicks
) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("mud_state");

    public static final Type<S2CMudStatePayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<S2CMudStatePayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT,
        S2CMudStatePayload::entityId,
        StreamCodecs.VAR_INT,
        S2CMudStatePayload::remainingTicks,
        S2CMudStatePayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
