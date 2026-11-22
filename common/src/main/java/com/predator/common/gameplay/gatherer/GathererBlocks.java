package com.predator.common.gameplay.gatherer;

import com.blib.api.common.registry.v1.BLibHolder;
import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** The Gatherer Station, registered through {@link PredatorBlocks#REGISTRY}. */
public final class GathererBlocks {

    public static final BLibHolder<GathererStationBlock> GATHERER_STATION = PredatorBlocks.REGISTRY.createHolder(
        "gatherer_station",
        () -> new GathererStationBlock(
            BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .requiresCorrectToolForDrops()
                .strength(2.0F, 6.0F)
                .sound(SoundType.STONE)
                .noOcclusion()
        )
    );

    private GathererBlocks() {}

    /** Loading this class queues the holder; called before the block registry flushes. */
    public static void bootstrap() {}
}
