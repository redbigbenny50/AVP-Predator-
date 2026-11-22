package com.predator.common.network.packet;

import com.just.codec.stream.RecordStreamCodec;
import com.just.codec.stream.StreamCodec;
import com.just.codec.stream.impl.StreamCodecs;
import com.predator.PredatorResources;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 18 - the shoulder caster's trigger and target, from the shooter's client: pressed, released, abandoned, or a new
 * target (an entity id, -1 for none, and whether its lock has closed). The server decides what any of it means
 * (ShoulderCaster).
 *
 * @param action   {@link #PRESS}, {@link #RELEASE}, {@link #CANCEL}, {@link #TARGET}, {@link #TOGGLE_TARGETING} or
 *                 {@link #STAND_DOWN}
 * @param targetId the target's entity id, or -1 - read for {@link #TARGET}
 * @param locked   whether the lock has closed - read for {@link #TARGET}
 */
public record C2SShoulderCasterPayload(
    int action,
    int targetId,
    boolean locked
) implements CustomPacketPayload {

    /** The button went down. */
    public static final int PRESS = 0;

    /** The button came up. */
    public static final int RELEASE = 1;

    /** The charge was abandoned. */
    public static final int CANCEL = 2;

    /** The target changed, or its lock closed. */
    public static final int TARGET = 3;

    /** Nov 21 - the auto-targeting hotkey. */
    public static final int TOGGLE_TARGETING = 4;

    /** Nov 21 - the stand down hotkey. */
    public static final int STAND_DOWN = 5;

    /** The payload's id. */
    public static final ResourceLocation PAYLOAD_ID = PredatorResources.location("shoulder_caster");

    /** The payload's type. */
    public static final Type<C2SShoulderCasterPayload> TYPE = new Type<>(PAYLOAD_ID);

    /** The wire format. */
    public static final StreamCodec<C2SShoulderCasterPayload> CODEC = RecordStreamCodec.of(
        StreamCodecs.VAR_INT,
        C2SShoulderCasterPayload::action,
        StreamCodecs.VAR_INT,
        C2SShoulderCasterPayload::targetId,
        StreamCodecs.BOOLEAN,
        C2SShoulderCasterPayload::locked,
        C2SShoulderCasterPayload::new
    );

    /**
     * {@return a trigger payload}
     *
     * @param action the trigger action
     */
    public static C2SShoulderCasterPayload of(int action) {
        return new C2SShoulderCasterPayload(action, -1, false);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
