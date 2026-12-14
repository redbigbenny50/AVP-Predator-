package com.predator.common.gameplay.whip;

import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * The whip: left click cracks it ({@link WhipLashEntity}). It has no right-click use, so the click passes to the worn
 * gauntlet, where the grapple lives. Sword-enchantable, so Sharpness, Fire Aspect and Looting apply to the lash.
 */
public class WhipItem extends Item {

    /** Ticks between equip sounds, so switching back and forth does not machine-gun it. */
    private static final int EQUIP_SOUND_COOLDOWN_TICKS = 10;

    public WhipItem() {
        super(new Item.Properties().stacksTo(1).durability(Tiers.DIAMOND.getUses()));
    }

    /**
     * Called from MixinLivingEntity_WhipSwing: {@code Item.onEntitySwing} is NeoForge-only, so the swing is caught on
     * {@code LivingEntity.swing}, which also fires for a click at air. {@code canSwing} refuses while the lash is on
     * cooldown.
     */
    public static void onSwing(Player player, ItemStack stack) {
        if (!player.level().isClientSide && canSwing(player)) {
            swing(player, stack);
        }
    }

    private static boolean canSwing(Player player) {
        return !player.getCooldowns().isOnCooldown(player.getMainHandItem().getItem());
    }

    private static void swing(Player player, ItemStack stack) {
        var level = player.level();

        level.addFreshEntity(new WhipLashEntity(level, player, stack));
        // The crack, as the cord extends.
        level.playSound(
            null,
            player.blockPosition(),
            PredatorSoundEvents.WHIP_ATTACK.get(),
            SoundSource.PLAYERS,
            1.0F,
            WhipCord.variedPitch(level.getRandom(), WhipTuning.SOUND_PITCH_SPREAD)
        );
        player.getCooldowns().addCooldown(stack.getItem(), WhipTuning.LASH_COOLDOWN_TICKS);
        stack.hurtAndBreak(1, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
    }

    /**
     * Plays the coil when the whip becomes the selected item, not every tick; a short cooldown stops slot-flicking from
     * repeating it.
     */
    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);

        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }

        // Inventory.tick passes selected = (index == hotbar slot) for every compartment, so the offhand and armour are
        // also
        // "selected". Identity against the main hand is the real test.
        selected = selected && player.getMainHandItem() == stack;

        var wasSelected = stack.getOrDefault(PredatorDataComponents.WHIP_WAS_SELECTED.get(), false);

        if (selected == wasSelected) {
            return;
        }

        stack.set(PredatorDataComponents.WHIP_WAS_SELECTED.get(), selected);

        if (selected && player.tickCount > EQUIP_SOUND_COOLDOWN_TICKS) {
            level.playSound(
                null,
                player.blockPosition(),
                PredatorSoundEvents.WHIP_EQUIP.get(),
                SoundSource.PLAYERS,
                0.8F,
                // Half spread: coiling is the same motion every time.
                WhipCord.variedPitch(level.getRandom(), WhipTuning.SOUND_PITCH_SPREAD * 0.5F)
            );
        }
    }

    /**
     * {@return whether the cord is out, for the model predicate that swaps to the empty-handle sprite} Client side this
     * asks the hooks the client can see, so it works for every player on a dedicated server.
     */
    public static boolean isExtended(ItemStack stack, @NotNull LivingEntity holder) {
        return holder instanceof Player player && WhipGrapple.hookOf(player) != null;
    }

    /** Server tick for every player: runs the reel, and nothing at all when no hook is out. */
    public static void tickPlayer(Player player) {
        if (player.level() instanceof ServerLevel) {
            WhipGrapple.tick(player);
        }
    }

    /**
     * The whip is in the sword enchantable tags, but the enchanting table offers nothing while this is 0. 11 is the
     * veritanium tier's own value in PredatorTiers.
     */
    @Override
    public int getEnchantmentValue() {
        return 11;
    }
}
