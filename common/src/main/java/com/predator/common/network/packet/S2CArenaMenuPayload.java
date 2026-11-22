package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Nov 8 - the lists an arena screen shows, sent once when it opens (menus carry no extra data here): the mod groups,
 * each group's mobs ({@code "group|entity id or mixed|1 if it fits"}; the client names them from its own registry) and
 * the altar's loadout names.
 */
public record S2CArenaMenuPayload(
    int containerId,
    List<String> mods,
    List<String> mobs,
    List<String> loadouts
) implements CustomPacketPayload {

    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("arena_menu");

    public static final Type<S2CArenaMenuPayload> TYPE = new Type<>(PAYLOAD_ID);

    public static final StreamCodec<S2CArenaMenuPayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT,
        S2CArenaMenuPayload::containerId,
        StreamCodecs.STRING_UTF8.asList(),
        S2CArenaMenuPayload::mods,
        StreamCodecs.STRING_UTF8.asList(),
        S2CArenaMenuPayload::mobs,
        StreamCodecs.STRING_UTF8.asList(),
        S2CArenaMenuPayload::loadouts,
        S2CArenaMenuPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
