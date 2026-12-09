package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Phase 1 of a hunt: show only the hunted player a cloaked yautja standing at this spot, facing {@code yaw}, that fades
 * as they get close. It exists only on that client; nothing on the server, nothing to hit or be hit by.
 */
public record S2CHunterGlimpsePayload(
    double x,
    double y,
    double z,
    float yaw,
    // The rank of the Hunter being glimpsed (a YautjaTier name), so the client can dress it as one.
    String tier
) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("hunter_glimpse");

    public static final Type<S2CHunterGlimpsePayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<S2CHunterGlimpsePayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.DOUBLE,
        S2CHunterGlimpsePayload::x,
        StreamCodecs.DOUBLE,
        S2CHunterGlimpsePayload::y,
        StreamCodecs.DOUBLE,
        S2CHunterGlimpsePayload::z,
        StreamCodecs.FLOAT,
        S2CHunterGlimpsePayload::yaw,
        StreamCodecs.STRING_UTF8,
        S2CHunterGlimpsePayload::tier,
        S2CHunterGlimpsePayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
