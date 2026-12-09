package com.predator.common.gameplay.wright.piece;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A Wright piece with storage (Stone Storage Chest, Lapis Inlaid Box, Storage Coffer, Woven Basket, Sarcophagus). Only
 * these are block-entity blocks: an {@link EntityBlock} reports {@code hasBlockEntity()}, which pistons and Carry
 * On-style mods treat as holding data, so plain pieces use {@link WrightPieceBlock}.
 */
public class WrightStoragePieceBlock extends WrightPieceBlock implements EntityBlock {

    public WrightStoragePieceBlock(Properties properties, WrightPieceSpec spec) {
        super(properties, spec);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return isOrigin(state) ? new WrightStorageBlockEntity(pos, state) : null;
    }
}
