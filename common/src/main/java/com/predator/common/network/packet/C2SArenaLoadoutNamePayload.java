package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** Nov 8 - the loadout editor's NAME field, sent when the player changes it. */
public record C2SArenaLoadoutNamePayload(
    int containerId,
    String name
) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("arena_loadout_name");

    public static final Type<C2SArenaLoadoutNamePayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<C2SArenaLoadoutNamePayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT,
        C2SArenaLoadoutNamePayload::containerId,
        StreamCodecs.STRING_UTF8,
        C2SArenaLoadoutNamePayload::name,
        C2SArenaLoadoutNamePayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
