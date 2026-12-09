package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Broadcast to every client tracking {@code entityId} when that player starts or stops winding up a hand-caster shot.
 * The third-person arm pose runs for every rendered player, so the charge must be per player and synced; held items are
 * already synced by vanilla.
 */
public record S2CCasterChargePayload(
    int entityId,
    boolean charging
) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("caster_charge");

    public static final Type<S2CCasterChargePayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<S2CCasterChargePayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT,
        S2CCasterChargePayload::entityId,
        StreamCodecs.BOOLEAN,
        S2CCasterChargePayload::charging,
        S2CCasterChargePayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
