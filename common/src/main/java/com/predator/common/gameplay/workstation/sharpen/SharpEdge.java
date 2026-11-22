package com.predator.common.gameplay.workstation.sharpen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Nov 8 - the Metalsmith's edge on a weapon: extra damage for a number of hits.
 *
 * @param bonus extra damage per hit
 * @param hits  hits left; the edge is gone at 0
 * @param edge  what it was honed with (flint, iron, diamond, veritanium), for the tooltip
 */
public record SharpEdge(
    float bonus,
    int hits,
    String edge
) {

    public static final Codec<SharpEdge> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
            Codec.FLOAT.fieldOf("bonus").forGetter(SharpEdge::bonus),
            Codec.INT.fieldOf("hits").forGetter(SharpEdge::hits),
            Codec.STRING.fieldOf("edge").forGetter(SharpEdge::edge)
        ).apply(instance, SharpEdge::new)
    );

    public static final StreamCodec<ByteBuf, SharpEdge> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.FLOAT,
        SharpEdge::bonus,
        ByteBufCodecs.VAR_INT,
        SharpEdge::hits,
        ByteBufCodecs.STRING_UTF8,
        SharpEdge::edge,
        SharpEdge::new
    );

    /** {@return the same edge after one hit} */
    public SharpEdge used() {
        return new SharpEdge(bonus, hits - 1, edge);
    }
}
