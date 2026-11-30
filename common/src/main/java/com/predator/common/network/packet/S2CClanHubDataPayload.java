package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 29 - the numbers the faction hub's clans page shows: this player's honor, hunts won, Jungle Clan rep, trophy
 * honor sold today, and their hunts (automatic or not, challenges unlocked, a hunt under way, the challenge called and
 * the days left to wait for the next tier and champion challenge).
 */
public record S2CClanHubDataPayload(
    int honor,
    int huntsWon,
    int jungleRep,
    int soldToday,
    boolean autoHunt,
    boolean challengesUnlocked,
    boolean huntBusy,
    String challenge,
    int tierWait,
    int championWait
) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("clan_hub_data");

    public static final Type<S2CClanHubDataPayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<S2CClanHubDataPayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT,
        S2CClanHubDataPayload::honor,
        StreamCodecs.VAR_INT,
        S2CClanHubDataPayload::huntsWon,
        StreamCodecs.INT,
        S2CClanHubDataPayload::jungleRep,
        StreamCodecs.VAR_INT,
        S2CClanHubDataPayload::soldToday,
        StreamCodecs.BOOLEAN,
        S2CClanHubDataPayload::autoHunt,
        StreamCodecs.BOOLEAN,
        S2CClanHubDataPayload::challengesUnlocked,
        StreamCodecs.BOOLEAN,
        S2CClanHubDataPayload::huntBusy,
        StreamCodecs.STRING_UTF8,
        S2CClanHubDataPayload::challenge,
        StreamCodecs.VAR_INT,
        S2CClanHubDataPayload::tierWait,
        StreamCodecs.VAR_INT,
        S2CClanHubDataPayload::championWait,
        S2CClanHubDataPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
