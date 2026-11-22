package com.predator.common.gameplay.statue;

import com.blib.api.common.registry.v1.BLibHolder;
import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Nov 8 - the 40 Mason statues, one block each, registered through {@link PredatorBlocks#REGISTRY}. */
public final class StatueBlocks {

    private static final Map<StatueKind, BLibHolder<StatueBlock>> BY_KIND = new EnumMap<>(StatueKind.class);

    static {
        for (var kind : StatueKind.values()) {
            BY_KIND.put(
                kind,
                PredatorBlocks.REGISTRY.createHolder(
                    kind.id(),
                    // Like the Wright pieces: a piston must never push one part out of a statue (it would break the
                    // rest
                    // and leave an orphan part), and a statue's parts are not solid for suffocation, sight or redstone.
                    () -> new StatueBlock(
                        BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS)
                            .strength(2.0F, 6.0F)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
                            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                            .isRedstoneConductor((state, level, pos) -> false)
                            .isSuffocating((state, level, pos) -> false)
                            .isViewBlocking((state, level, pos) -> false),
                        kind
                    )
                )
            );
        }
    }

    public static final List<BLibHolder<StatueBlock>> ALL = List.copyOf(BY_KIND.values());

    private StatueBlocks() {}

    public static BLibHolder<StatueBlock> get(StatueKind kind) {
        return BY_KIND.get(kind);
    }

    public static Map<StatueKind, BLibHolder<StatueBlock>> byKind() {
        return Collections.unmodifiableMap(BY_KIND);
    }

    /** Loading this class queues the holders; called before the block registry flushes. */
    public static void bootstrap() {}
}
