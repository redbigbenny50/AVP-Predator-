package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** Nov 29 - sell one cleaned skull of this item id to the Jungle Clan. The server finds it in the inventory itself. */
public record C2SShopSellPayload(String item) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("shop_sell");

    public static final Type<C2SShopSellPayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<C2SShopSellPayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.STRING_UTF8,
        C2SShopSellPayload::item,
        C2SShopSellPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
