package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Dec 1 - the "your history" numbers on the faction hub's Clan History page: this player's own record with the Jungle
 * Clan, and the Midnight Clan members they have killed; nobody else's. Sent with {@link S2CClanHubDataPayload} when the
 * hub opens.
 */
public record S2CClanHistoryPayload(
    int huntsLost,
    int challengesWon,
    int challengesIssued,
    int membersSlain,
    int huntersDefeated,
    int championsDefeated,
    int midnightSlain,
    int midnightHunters,
    int midnightChampions
) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("clan_history");

    public static final Type<S2CClanHistoryPayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<S2CClanHistoryPayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT,
        S2CClanHistoryPayload::huntsLost,
        StreamCodecs.VAR_INT,
        S2CClanHistoryPayload::challengesWon,
        StreamCodecs.VAR_INT,
        S2CClanHistoryPayload::challengesIssued,
        StreamCodecs.VAR_INT,
        S2CClanHistoryPayload::membersSlain,
        StreamCodecs.VAR_INT,
        S2CClanHistoryPayload::huntersDefeated,
        StreamCodecs.VAR_INT,
        S2CClanHistoryPayload::championsDefeated,
        StreamCodecs.VAR_INT,
        S2CClanHistoryPayload::midnightSlain,
        StreamCodecs.VAR_INT,
        S2CClanHistoryPayload::midnightHunters,
        StreamCodecs.VAR_INT,
        S2CClanHistoryPayload::midnightChampions,
        S2CClanHistoryPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
