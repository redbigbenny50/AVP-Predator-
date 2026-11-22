package com.predator.common.gameplay.workstation;

import com.blib.api.common.registry.v1.BLibHolder;
import com.predator.common.gameplay.workstation.feast.FeastPlatterBlock;
import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Nov 8 - the blocks the worshipper workstations make, registered through {@link PredatorBlocks#REGISTRY}. */
public final class WorkstationBlocks {

    /** The Butcher's Hunter's Feast. Breaks like cake: no drop (eat it instead). */
    public static final BLibHolder<FeastPlatterBlock> HUNTERS_FEAST = PredatorBlocks.REGISTRY.createHolder(
        "hunters_feast",
        () -> new FeastPlatterBlock(
            BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(0.5F)
                .sound(SoundType.WOOD)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY)
        )
    );

    private WorkstationBlocks() {}

    /** Loading this class queues the holder; called before the block registry flushes. */
    public static void bootstrap() {}
}
