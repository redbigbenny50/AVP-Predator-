package com.predator.common.gameplay.wright.piece;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A Wright piece whose cloth takes a dye (rug, mats, cushions, flower bundle, reed bed, hammock, banner pole, market
 * stall). Only the cloth's main colour changes; each colour is its own copy of the furniture atlas. Recoloured by a dye
 * bucket, the dye liquid or a plain dye; every part changes together, the item keeps it, and a water cauldron washes
 * the item back.
 */
public class DyeablePieceBlock extends WrightPieceBlock {

    public static final EnumProperty<PieceColor> COLOR = EnumProperty.create("color", PieceColor.class);

    public DyeablePieceBlock(Properties properties, @Nullable WrightPieceSpec spec) {
        super(properties, spec);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(COLOR);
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
        if (stack.getItem() instanceof DyeItem dye) {
            if (state.getValue(COLOR) == PieceColor.of(dye.getDyeColor())) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }

            if (!level.isClientSide && DyeablePieces.recolor(level, pos, state, PieceColor.of(dye.getDyeColor()))) {
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.DYE_USE, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
                stack.consume(1, player);
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
}
