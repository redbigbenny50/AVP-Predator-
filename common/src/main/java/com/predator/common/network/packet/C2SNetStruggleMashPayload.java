package com.predator.common.network.packet;

import com.just.codec.stream.StreamCodec;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** One struggle input from a netted player. Carries no data: the server already knows who is netted. */
public class C2SNetStruggleMashPayload implements CustomPacketPayload {

    public static final C2SNetStruggleMashPayload INSTANCE = new C2SNetStruggleMashPayload();

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("net_struggle_mash");

    public static final Type<C2SNetStruggleMashPayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<C2SNetStruggleMashPayload> CODEC = StreamCodec.unit(INSTANCE);

    private C2SNetStruggleMashPayload() {}

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
