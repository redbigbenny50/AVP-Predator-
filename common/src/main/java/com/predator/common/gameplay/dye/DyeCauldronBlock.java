package com.predator.common.gameplay.dye;

import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;

/**
 * A cauldron of one colour of dye (three levels, like water). A full dye bucket fills an empty cauldron; an empty
 * bucket takes a full one back; dipping a dyeable item recolours it and uses one level. Colours never mix.
 */
public class DyeCauldronBlock extends LayeredCauldronBlock {

    private final DyeColor color;

    public DyeCauldronBlock(DyeColor color, BlockBehaviour.Properties properties) {
        // Its own empty interaction map: every interaction is handled in useItemOn below.
        super(
            Biome.Precipitation.NONE,
            new CauldronInteraction.InteractionMap("avp_predator_" + color.getName() + "_dye", new HashMap<>()),
            properties
        );
        this.color = color;
    }

    public DyeColor color() {
        return color;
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
        // Empty bucket on a FULL cauldron: the dye comes back out as a full bucket.
        if (stack.is(Items.BUCKET)) {
            if (!isFull(state)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }

            if (!level.isClientSide) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(DyeItems.bucket(color).get())));
                level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        // Leather and anything else vanilla dyes by colour component.
        if (stack.is(ItemTags.DYEABLE)) {
            if (!level.isClientSide) {
                var dyed = DyedItemColor.applyDyes(stack.copyWithCount(1), List.of(DyeItem.byColor(color)));
                swapOne(player, hand, stack, dyed);
                lowerFillLevel(state, level, pos);
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.5F, 1.4F);
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        // Anything in a dyeable family (wool, glass, terracotta, beds...): the whole stack in one dip.
        if (!level.isClientSide) {
            var recolored = Dyeables.recolored(stack, color);

            if (recolored.isEmpty()) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }

            player.setItemInHand(hand, recolored);
            lowerFillLevel(state, level, pos);
            level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.5F, 1.4F);
            return ItemInteractionResult.SUCCESS;
        }

        // Client side the dyeable table (server data) isn't loaded. Every dyeable family is a block item (wool, glass,
        // terracotta, beds, candles...), so only those answer SUCCESS and the server decides; food, a bow, a pearl or a
        // potion pass on and are used as normal.
        return stack.getItem() instanceof net.minecraft.world.item.BlockItem
            ? ItemInteractionResult.SUCCESS
            : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static void swapOne(Player player, InteractionHand hand, ItemStack held, ItemStack result) {
        if (held.getCount() == 1) {
            player.setItemInHand(hand, result);
            return;
        }

        held.shrink(1);

        if (!player.getInventory().add(result)) {
            player.drop(result, false);
        }
    }

    @Override
    protected boolean canReceiveStalactiteDrip(@NotNull net.minecraft.world.level.material.Fluid fluid) {
        return false;
    }

    @Override
    public @NotNull ItemStack getCloneItemStack(@NotNull LevelReader level, @NotNull BlockPos pos, @NotNull BlockState state) {
        return new ItemStack(Items.CAULDRON);
    }
}
