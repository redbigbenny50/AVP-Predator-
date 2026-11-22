package com.predator.common.gameplay.dye;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A bucket of one colour of dye, good for {@link #USES} uses.
 * <ul>
 * <li>Right-click a dyeable block: recolours it, 1 use. A block already this colour costs nothing.</li>
 * <li>Right-click anything else while FULL (never used): pours one source block of the liquid; the bucket comes back
 * empty. A used bucket cannot pour.</li>
 * <li>Right-click an empty cauldron while full: fills it with this colour.</li>
 * <li>In any recipe that wants this colour's dye: it counts as that dye and comes back with one use less.</li>
 * </ul>
 * The last use hands back an empty bucket.
 */
public class DyeBucketItem extends Item {

    public static final int USES = 64;

    private final DyeColor color;

    public DyeBucketItem(DyeColor color, Properties properties) {
        super(properties.durability(USES).stacksTo(1));
        this.color = color;
    }

    public DyeColor color() {
        return color;
    }

    public static boolean isFull(ItemStack stack) {
        return stack.getDamageValue() == 0;
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var player = context.getPlayer();
        var stack = context.getItemInHand();
        var state = level.getBlockState(pos);

        // ⚠ As vanilla's own bucket asks: spawn protection, other mods' claims, adventure mode and a fighting arena all
        // answer here. Without it a dye bucket poured and recoloured where nothing else may be used.
        if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), stack)) {
            return InteractionResult.FAIL;
        }

        // 1. An empty cauldron: fill it (full bucket only).
        if (state.is(Blocks.CAULDRON)) {
            if (!isFull(stack)) {
                return InteractionResult.FAIL;
            }

            if (!level.isClientSide) {
                level.setBlockAndUpdate(
                    pos,
                    DyeBlocks.cauldron(color)
                        .get()
                        .defaultBlockState()
                        .setValue(LayeredCauldronBlock.LEVEL, LayeredCauldronBlock.MAX_FILL_LEVEL)
                );
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                emptied(player, context);
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // 2. A dyeable block: recolour it.
        if (!level.isClientSide && Dyeables.recolor(level, pos, color)) {
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            useOnce(player, context);
            return InteractionResult.SUCCESS;
        }

        // 3. Pour, full bucket only, into the clicked block if it can be replaced, else the one in front of the face.
        if (!isFull(stack)) {
            return InteractionResult.PASS;
        }

        BlockPos target = state.canBeReplaced() ? pos : pos.relative(context.getClickedFace());

        if (!level.getBlockState(target).canBeReplaced()) {
            return InteractionResult.FAIL;
        }

        // The block poured into may be the one in front of the face - it has to be allowed too.
        if (player != null && !player.mayUseItemAt(target, context.getClickedFace(), stack)) {
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide) {
            // Dye counts as water, so like water it boils away in the Nether (same sound and smoke as a water bucket).
            if (level.dimensionType().ultraWarm()) {
                level.playSound(
                    null,
                    target,
                    SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.BLOCKS,
                    0.5F,
                    2.6F + (level.random.nextFloat() - level.random.nextFloat()) * 0.8F
                );

                if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                    serverLevel.sendParticles(
                        net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
                        target.getX() + 0.5,
                        target.getY() + 0.5,
                        target.getZ() + 0.5,
                        8,
                        0.3,
                        0.3,
                        0.3,
                        0.0
                    );
                }

                emptied(player, context);
                return InteractionResult.SUCCESS;
            }

            // As vanilla's bucket does: a replaceable non-liquid block (a torch, grass, snow layer) breaks and drops
            // its item first instead of vanishing.
            var replaced = level.getBlockState(target);

            if (!replaced.isAir() && !replaced.liquid()) {
                level.destroyBlock(target, true);
            }

            level.setBlock(target, DyeBlocks.liquid(color).get().defaultBlockState(), 11);
            level.playSound(null, target, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.FLUID_PLACE, target);
            emptied(player, context);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** One use spent; the last one turns the bucket back into an empty bucket. Free in creative. */
    private static void useOnce(Player player, UseOnContext context) {
        if (player != null && player.getAbilities().instabuild) {
            return;
        }

        var stack = context.getItemInHand();
        var next = afterOneUse(stack);

        if (player != null) {
            player.setItemInHand(context.getHand(), next);
        }
    }

    /** The bucket's whole content poured out. Free in creative. */
    private static void emptied(Player player, UseOnContext context) {
        if (player != null && !player.getAbilities().instabuild) {
            player.setItemInHand(context.getHand(), new ItemStack(Items.BUCKET));
        }
    }

    /** What this bucket becomes after one use: one more point of wear, or an empty bucket on its last use. */
    public static ItemStack afterOneUse(ItemStack stack) {
        var next = stack.copyWithCount(1);
        var damage = next.getDamageValue() + 1;

        if (damage >= next.getMaxDamage()) {
            return new ItemStack(Items.BUCKET);
        }

        next.setDamageValue(damage);
        return next;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Crafting remainder: the bucket comes back with one use less.
    // ⚠ These are NOT overrides in :common (vanilla's remainder is per item, not per stack). They override the loaders'
    // stack-aware hooks at runtime: NeoForge's IItemExtension#hasCraftingRemainingItem / #getCraftingRemainingItem and
    // Fabric's FabricItem#getRecipeRemainder - all three have exactly these signatures and are interface defaults that
    // the loader mixes into Item.
    // ---------------------------------------------------------------------------------------------------------------

    /** NeoForge. */
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    /** NeoForge. */
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return afterOneUse(stack);
    }

    /** Fabric. */
    public ItemStack getRecipeRemainder(ItemStack stack) {
        return afterOneUse(stack);
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack stack,
        @NotNull TooltipContext context,
        @NotNull List<Component> tooltip,
        @NotNull TooltipFlag flag
    ) {
        var left = stack.getMaxDamage() - stack.getDamageValue();
        tooltip.add(Component.literal(left + " / " + stack.getMaxDamage() + " uses").withStyle(ChatFormatting.GRAY));

        if (!isFull(stack)) {
            tooltip.add(Component.literal("Used - can no longer pour").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
