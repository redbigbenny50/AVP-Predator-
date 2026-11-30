package com.predator.common.network.packet;

import com.just.codec.stream.StreamCodec;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** Nov 29 - the faction hub's clans page opened: send this player's honor and hunts won. Carries nothing. */
public class C2SClanHubRequestPayload implements CustomPacketPayload {

    public static final C2SClanHubRequestPayload INSTANCE = new C2SClanHubRequestPayload();

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("clan_hub_request");

    public static final Type<C2SClanHubRequestPayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<C2SClanHubRequestPayload> CODEC = StreamCodec.unit(INSTANCE);

    private C2SClanHubRequestPayload() {}

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
