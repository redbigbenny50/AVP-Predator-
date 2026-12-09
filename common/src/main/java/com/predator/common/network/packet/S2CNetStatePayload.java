package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Tells tracking clients that a mob is netted or freed, so they can draw the overlay. A payload rather than synched
 * entity data, since a net catches any mob, including other mods' with no accessor to add.
 */
public record S2CNetStatePayload(
    int entityId,
    boolean netted
) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("net_state");

    public static final Type<S2CNetStatePayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<S2CNetStatePayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT,
        S2CNetStatePayload::entityId,
        StreamCodecs.BOOLEAN,
        S2CNetStatePayload::netted,
        S2CNetStatePayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
