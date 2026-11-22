package com.predator.common.gameplay.wright.piece;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A Wright piece with storage (Stone Storage Chest, Lapis Inlaid Box, Storage Coffer, Woven Basket, Sarcophagus).
 * <p>
 * ⚠ Only these are block-entity blocks. Every state of an {@link EntityBlock} reports {@code hasBlockEntity()}, which
 * makes pistons, Carry On-style mods and some structure code treat the block as holding data; plain pieces must never
 * say that, so they use {@link WrightPieceBlock} directly. The storage itself lives on the origin block only.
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
