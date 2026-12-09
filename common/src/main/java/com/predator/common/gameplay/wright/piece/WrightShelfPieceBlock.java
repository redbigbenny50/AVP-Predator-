package com.predator.common.gameplay.wright.piece;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A Wright piece with display spots, each showing its default group (pots, codices, idols) until filled. Right-click a
 * spot with an item to place or swap it; with an empty hand to take it back. Sneak-click places blocks as normal.
 * Breaking drops only what was put on it. The spot used is the one whose default group is nearest the click.
 */
public class WrightShelfPieceBlock extends WrightPieceBlock implements EntityBlock {

    /** A click further than this (pixels) from every spot picks none. */
    private static final double REACH = 9.0;

    public WrightShelfPieceBlock(Properties properties, WrightPieceSpec spec) {
        super(properties, spec);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return isOrigin(state) ? new WrightShelfBlockEntity(pos, state) : null;
    }

    /** The spot nearest the click, or -1. */
    public int spotAt(BlockState state, BlockPos pos, BlockHitResult hit) {
        var slots = spec().slots();

        if (slots.length == 0) {
            return -1;
        }

        var origin = originOf(pos, state);
        // Shelves never mirror (the renderer draws them unflipped), so neither does the click.
        var local = toPiece(origin, state.getValue(FACING), false, hit.getLocation());
        int best = -1;
        double bestDistance = REACH * REACH;

        for (int i = 0; i < slots.length; i++) {
            var slot = slots[i];

            if (slot.length < 7) {
                continue;
            }

            var dx = local.x - slot[4];
            var dy = local.y - slot[5];
            var dz = local.z - slot[6];
            var distance = dx * dx + dy * dy + dz * dz;

            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }

        return best;
    }

    private @Nullable WrightShelfBlockEntity shelf(Level level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(originOf(pos, state)) instanceof WrightShelfBlockEntity shelf ? shelf : null;
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(
        @NotNull ItemStack stack,
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull InteractionHand hand,
        @NotNull BlockHitResult hit
    ) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        var spot = spotAt(state, pos, hit);
        var shelf = shelf(level, pos, state);

        if (spot < 0 || shelf == null || spot >= shelf.size()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (!level.isClientSide) {
            var old = shelf.put(spot, stack.copyWithCount(1));
            stack.consume(1, player);

            if (!old.isEmpty() && !player.getInventory().add(old)) {
                player.drop(old, false);
            }

            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hit
    ) {
        // Empty hand only: vanilla also arrives here with an item held after a PASS above.
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }

        var spot = spotAt(state, pos, hit);
        var shelf = shelf(level, pos, state);

        if (spot < 0 || shelf == null || spot >= shelf.size() || shelf.get(spot).isEmpty()) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide) {
            var taken = shelf.put(spot, ItemStack.EMPTY);

            if (!player.getInventory().add(taken)) {
                player.drop(taken, false);
            }

            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
