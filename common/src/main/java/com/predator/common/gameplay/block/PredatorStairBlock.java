package com.predator.common.gameplay.block;

import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A plain stair. Exists because vanilla's StairBlock constructor is protected; NeoForge's access transformer widens it,
 * so {@code new StairBlock(...)} would compile there but fail in {@code :common}.
 */
public class PredatorStairBlock extends StairBlock {

    public PredatorStairBlock(BlockState baseState, Properties properties) {
        super(baseState, properties);
    }
}
