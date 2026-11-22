package com.predator.common.gameplay.pedestal;

import com.blib.api.common.registry.v1.BLibHolder;
import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Nov 10 - the ovomorph pedestal. */
public final class PedestalBlocks {

    // Like the statues: a piston must never push one part out of it (it would break the rest and leave an orphan
    // part), and its parts are not solid for suffocation or sight.
    public static final BLibHolder<OvomorphPedestalBlock> OVOMORPH_PEDESTAL = PredatorBlocks.REGISTRY.createHolder(
        "ovomorph_pedestal",
        () -> new OvomorphPedestalBlock(
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS)
                .strength(2.0F, 6.0F)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .pushReaction(PushReaction.BLOCK)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false)
        )
    );

    private PedestalBlocks() {}

    /** Loading this class queues the holder; called before the block registry flushes. */
    public static void bootstrap() {}
}
