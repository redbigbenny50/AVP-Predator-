package com.predator.common.gameplay.arena;

import com.blib.api.common.registry.v1.BLibHolder;
import com.predator.common.registry.init.PredatorBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Nov 8 - the Arena Altar and Arena Totem. */
public final class ArenaBlocks {

    public static final BLibHolder<ArenaAltarBlock> ARENA_ALTAR = PredatorBlocks.REGISTRY.createHolder(
        "arena_altar",
        () -> new ArenaAltarBlock(
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS)
                .strength(3.0F, 9.0F)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .pushReaction(PushReaction.BLOCK)
                // The braziers: orange while choosing, brighter green once the arena is complete.
                .lightLevel(state -> switch (state.getValue(ArenaAltarBlock.STAGE)) {
                    case IDLE -> 0;
                    case SELECTING -> state.getValue(ArenaAltarBlock.PART) == ArenaAltarBlock.RIGHT ? 10 : 0;
                    case COMPLETE -> state.getValue(ArenaAltarBlock.PART) == ArenaAltarBlock.CENTER ? 0 : 12;
                })
        )
    );

    public static final BLibHolder<ArenaTotemBlock> ARENA_TOTEM = PredatorBlocks.REGISTRY.createHolder(
        "arena_totem",
        () -> new ArenaTotemBlock(
            BlockBehaviour.Properties.ofFullCopy(Blocks.BONE_BLOCK)
                .strength(1.5F, 6.0F)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .pushReaction(PushReaction.BLOCK)
                .lightLevel(
                    state -> state.getValue(ArenaTotemBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER
                        ? switch (state.getValue(ArenaTotemBlock.GLOW)) {
                            case UNLIT -> 0;
                            case ORANGE -> 8;
                            case GREEN -> 10;
                        }
                        : 0
                )
        )
    );

    private ArenaBlocks() {}

    public static void bootstrap() {}
}
