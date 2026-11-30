package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** Nov 29 - buy one offer (by its place in HonorShop.OFFERS) from the Jungle Clan. The server checks everything. */
public record C2SShopBuyPayload(int offer) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("shop_buy");

    public static final Type<C2SShopBuyPayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<C2SShopBuyPayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT,
        C2SShopBuyPayload::offer,
        C2SShopBuyPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
