package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Sent to every client tracking {@code entityId} when its cloak goes up or down, and to a client that starts tracking
 * an already-cloaked entity. Mob effects cannot carry this: vanilla does not send them to other clients. Water and rain
 * are not included, since both sides can read {@code isInWaterOrRain()}.
 */
public record S2CCloakStatePayload(
    int entityId,
    boolean cloaked
) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("cloak_state");

    public static final Type<S2CCloakStatePayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<S2CCloakStatePayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT,
        S2CCloakStatePayload::entityId,
        StreamCodecs.BOOLEAN,
        S2CCloakStatePayload::cloaked,
        S2CCloakStatePayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
