package com.predator.common.gameplay.workstation.bounty;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Nov 8 - a Tracker bounty carried on its Bounty Map: kill {@code need} of a quarry anywhere in the world; the honor is
 * granted on the last kill ([stated] "kills count anywhere", "honor is granted on the last kill").
 *
 * @param quarry the {@link BountyQuarry} id
 * @param need   how many to kill
 * @param done   how many so far
 * @param honor  honor paid on the last kill
 */
public record Bounty(
    String quarry,
    int need,
    int done,
    int honor
) {

    public static final Codec<Bounty> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
            Codec.STRING.fieldOf("quarry").forGetter(Bounty::quarry),
            Codec.INT.fieldOf("need").forGetter(Bounty::need),
            Codec.INT.fieldOf("done").forGetter(Bounty::done),
            Codec.INT.fieldOf("honor").forGetter(Bounty::honor)
        ).apply(instance, Bounty::new)
    );

    public static final StreamCodec<ByteBuf, Bounty> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8,
        Bounty::quarry,
        ByteBufCodecs.VAR_INT,
        Bounty::need,
        ByteBufCodecs.VAR_INT,
        Bounty::done,
        ByteBufCodecs.VAR_INT,
        Bounty::honor,
        Bounty::new
    );

    public Bounty killed() {
        return new Bounty(quarry, need, Math.min(need, done + 1), honor);
    }

    public boolean complete() {
        return done >= need;
    }
}
