package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 21 - the predMaskHud game rule, to one player: sent when they are first seen and whenever it changes
 * (MaskHudSync), since game rules are not sent to clients on their own.
 *
 * @param enabled whether the mask HUD is on in this world
 */
public record S2CMaskHudPayload(
    boolean enabled
) implements CustomPacketPayload {

    /** The payload's id. */
    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("mask_hud");

    /** The payload's type. */
    public static final Type<S2CMaskHudPayload> TYPE = new Type<>(PAYLOAD_ID);

    /** The wire format. */
    public static final StreamCodec<S2CMaskHudPayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.BOOLEAN,
        S2CMaskHudPayload::enabled,
        S2CMaskHudPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
