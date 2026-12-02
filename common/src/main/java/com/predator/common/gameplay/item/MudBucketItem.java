package com.predator.common.gameplay.item;

import com.predator.common.registry.init.PredatorMobEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

public class MudBucketItem extends SolidBucketItem {

    public static final int MUD_EFFECT_DURATION_TICKS = 2400;

    public MudBucketItem() {
        super(Blocks.MUD, SoundEvents.MUD_PLACE, new Item.Properties().stacksTo(1));
    }

    /**
     * ⚠⚠ Dec 2 - NOT THE MUD BLOCK'S ITEM. A bucket of a solid block is a BlockItem, and every BlockItem registers
     * itself as "the item for" its block when the game starts. Vanilla's own mud item registers first, so this bucket
     * then took its place: Blocks.MUD.asItem() became the MUD BUCKET. Pick-block on mud handed out a mud bucket, and
     * the Hunter's Journal recipe (written as "mud block and a book") was generated asking for a mud bucket instead.
     * Mud keeps its own item; the bucket only places mud.
     */
    @Override
    public void registerBlocks(@NotNull java.util.Map<net.minecraft.world.level.block.Block, Item> blockToItem, @NotNull Item item) {}

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        var itemStack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            player.addEffect(new MobEffectInstance(PredatorMobEffects.getMudHolder(), MUD_EFFECT_DURATION_TICKS));
            player.awardStat(Stats.ITEM_USED.get(this));
        }

        player.playSound(SoundEvents.BUCKET_EMPTY, 1.0F, 1.0F);
        return InteractionResultHolder.sidedSuccess(BucketItem.getEmptySuccessItem(itemStack, player), level.isClientSide());
    }
}
