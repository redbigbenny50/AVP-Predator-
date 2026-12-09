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
 * To a shoulder caster's shooter only: the entities attacking them right now. Mob targets live only on the server, so
 * the server works this out; the client puts attackers first in the auto lock and auto fire shoots only at them.
 *
 * @param entityIds the attackers' entity ids, sorted; empty when there are none or the targeting is off
 */
public record S2CShoulderCasterThreatsPayload(
    List<Integer> entityIds
) implements CustomPacketPayload {

    /** The payload's id. */
    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("shoulder_caster_threats");

    /** The payload's type. */
    public static final Type<S2CShoulderCasterThreatsPayload> TYPE = new Type<>(PAYLOAD_ID);

    /** The wire format. */
    public static final StreamCodec<S2CShoulderCasterThreatsPayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT.asList(),
        S2CShoulderCasterThreatsPayload::entityIds,
        S2CShoulderCasterThreatsPayload::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
