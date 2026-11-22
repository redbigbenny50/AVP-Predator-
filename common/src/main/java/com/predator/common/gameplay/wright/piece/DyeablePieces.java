package com.predator.common.gameplay.wright.piece;

import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/** Nov 8 - recolouring the dyeable furniture pieces, placed or as items. */
public final class DyeablePieces {

    /** The pieces the approved furniture list marked dyeable. */
    public static final Set<String> IDS = Set.of(
        "woven_rug",
        "prayer_mat",
        "shaman_mat",
        "floor_cushions",
        "flower_bundle",
        "reed_mat_bed",
        "hammock",
        "banner_pole",
        "market_stall"
    );

    private static boolean washingRegistered;

    private DyeablePieces() {}

    /** Recolours every part of the piece at {@code pos}. {@return whether it changed} */
    public static boolean recolor(Level level, BlockPos pos, BlockState state, PieceColor color) {
        if (!(state.getBlock() instanceof DyeablePieceBlock piece) || state.getValue(DyeablePieceBlock.COLOR) == color) {
            return false;
        }

        var changed = false;

        for (var part : piece.partPositions(pos, state)) {
            if (!level.isLoaded(part)) {
                continue;
            }

            var partState = level.getBlockState(part);

            if (partState.is(piece) && partState.getValue(DyeablePieceBlock.COLOR) != color) {
                level.setBlock(part, partState.setValue(DyeablePieceBlock.COLOR, color), Block.UPDATE_ALL);
                changed = true;
            }
        }

        return changed;
    }

    public static boolean isDyeable(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof DyeablePieceBlock;
    }

    public static PieceColor colorOf(ItemStack stack) {
        var color = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(DyeablePieceBlock.COLOR);
        return color == null ? PieceColor.NATURAL : color;
    }

    /**
     * {@return the item in {@code color} (a placed copy keeps it), or empty when it is not dyeable or already that
     * colour}
     */
    public static ItemStack recolored(ItemStack stack, DyeColor dye) {
        var color = PieceColor.of(dye);

        if (!isDyeable(stack) || colorOf(stack) == color) {
            return ItemStack.EMPTY;
        }

        var copy = stack.copy();
        copy.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(DyeablePieceBlock.COLOR, color));
        return copy;
    }

    /**
     * [stated] "wash it in a water cauldron": a dyed piece's item goes back to its natural colours and the water drops
     * a level, as vanilla washes dyed leather and banners. Added once, after the items exist (from the dyeables
     * reload).
     */
    public static void registerWashing() {
        if (washingRegistered) {
            return;
        }

        washingRegistered = true;
        CauldronInteraction wash = (state, level, pos, player, hand, stack) -> {
            if (colorOf(stack) == PieceColor.NATURAL) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }

            if (!level.isClientSide) {
                var washed = stack.copyWithCount(1);
                washed.remove(DataComponents.BLOCK_STATE);
                stack.shrink(1);

                if (stack.isEmpty()) {
                    player.setItemInHand(hand, washed);
                } else if (!player.getInventory().add(washed)) {
                    player.drop(washed, false);
                }

                LayeredCauldronBlock.lowerFillLevel(state, level, pos);
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.6F, 1.2F);
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        };

        for (var holder : StonePieces.ALL) {
            if (holder.get() instanceof DyeablePieceBlock piece) {
                CauldronInteraction.WATER.map().put(piece.asItem(), wash);
            }
        }
    }
}
