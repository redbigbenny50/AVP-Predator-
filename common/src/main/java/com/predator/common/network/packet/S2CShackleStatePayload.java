package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 29 - tells a client a mob is bound in Veritanium Shackles (or freed), so it draws the bands. The same shape as
 * the net's payload, for the same reason: shackles bind any mob, from any mod.
 */
public record S2CShackleStatePayload(
    int entityId,
    boolean shackled
) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("shackle_state");

    public static final Type<S2CShackleStatePayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<S2CShackleStatePayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT,
        S2CShackleStatePayload::entityId,
        StreamCodecs.BOOLEAN,
        S2CShackleStatePayload::shackled,
        S2CShackleStatePayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
