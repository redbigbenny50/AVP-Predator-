package com.predator.common.gameplay.item.bow;

import com.predator.common.gameplay.entity.projectile.PlasmaBoltArrowProjectile;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.function.Predicate;

/**
 * A plasma bow: draws like a bow, needs no arrows, fires a bolt that bursts in red particles. Extends BowItem for the
 * draw timing, use animation, pull-stage predicates and {@code getPowerForTime}, but has its own use() and
 * releaseUsing(): vanilla's consult {@code Player.getProjectile} and would refuse to draw or fire with no arrows.
 */
public class PlasmaBowItem extends BowItem {

    /** Ticks before it can be drawn again. Unlimited ammo needs some limit or it is a machine gun. */
    public static int COOLDOWN_TICKS = 12;

    /** Tougher than the veritanium bow: it costs no arrows, so durability is its only real limit. */
    private static final int DURABILITY = 768;

    /** Stops a bow in the hotbar announcing itself the moment a player logs in. */
    private static final int EQUIP_SOUND_GRACE_TICKS = 10;

    /** Acts on a change, not every tick: inventoryTick runs twenty times a second for every stack a player carries. */
    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);

        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }

        // "selected" is not "in the main hand": Inventory.tick passes selected = (index == hotbar slot) for every
        // compartment, offhand and armour included. Identity against the main hand is the real test.
        selected = selected && player.getMainHandItem() == stack;

        var wasSelected = stack.getOrDefault(PredatorDataComponents.PLASMA_BOW_WAS_SELECTED.get(), false);

        if (selected == wasSelected) {
            return;
        }

        stack.set(PredatorDataComponents.PLASMA_BOW_WAS_SELECTED.get(), selected);

        if (selected && player.tickCount > EQUIP_SOUND_GRACE_TICKS) {
            level.playSound(
                null,
                player.blockPosition(),
                PredatorSoundEvents.PLASMA_BOW_EQUIP.get(),
                SoundSource.PLAYERS,
                1.0F,
                1.0F
            );
        }
    }

    /** Ticks to a full draw. The hold loop begins here, once the draw sound has finished. */
    private static final int DRAW_TICKS = 18;

    /** Below this draw fraction the shot is refused, as vanilla does. */
    private static final float MINIMUM_POWER = 0.1F;

    public PlasmaBowItem() {
        super(new Properties().stacksTo(1).durability(DURABILITY));
    }

    /** Never consulted for ammo (see the class note); this only keeps the parent's contract honest. */
    @Override
    public @NotNull Predicate<ItemStack> getAllSupportedProjectiles() {
        return stack -> stack.is(Items.ARROW);
    }

    /** Always draws: there is no ammo to check. */
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        var stack = player.getItemInHand(hand);

        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        player.startUsingItem(hand);

        // The draw sound, once, at the start.
        level.playSound(null, player.blockPosition(), PredatorSoundEvents.PLASMA_BOW_DRAW.get(), SoundSource.PLAYERS, 1.0F, 1.0F);

        return InteractionResultHolder.consume(stack);
    }

    /**
     * Starts the hold loop at {@link #DRAW_TICKS}, when the 0.9 s draw sound ends, so the two do not overlap. Client
     * only: the loop is a client sound instance because it must be able to stop (see PlasmaBowHoldSound).
     */
    @Override
    public void onUseTick(@NotNull Level level, @NotNull LivingEntity entity, @NotNull ItemStack stack, int remaining) {
        super.onUseTick(level, entity, stack, remaining);

        if (!level.isClientSide || !(entity instanceof Player player)) {
            return;
        }

        if (getUseDuration(stack, entity) - remaining == DRAW_TICKS) {
            com.predator.client.sound.PlasmaBowClientSounds.startHold(player);
        }
    }

    @Override
    public void releaseUsing(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity shooter, int timeLeft) {
        if (!(shooter instanceof Player player)) {
            return;
        }

        var power = getPowerForTime(getUseDuration(stack, shooter) - timeLeft);

        if (power < MINIMUM_POWER) {
            return;
        }

        if (!level.isClientSide) {
            var bolt = new PlasmaBoltArrowProjectile(level, shooter);

            bolt.shootFromRotation(
                shooter,
                shooter.getXRot(),
                shooter.getYRot(),
                0.0F,
                // Constant speed: a plasma bolt is fired, so a weak charge means less damage, not a slower bolt.
                PlasmaBoltArrowProjectile.LAUNCH_SPEED,
                1.0F
            );
            bolt.setChargeDamage(power);
            bolt.setCritArrow(power >= 1.0F);
            level.addFreshEntity(bolt);

            stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        }

        level.playSound(
            null,
            player.getX(),
            player.getY(),
            player.getZ(),
            PredatorSoundEvents.PLASMA_BOW_FIRE.get(),
            SoundSource.PLAYERS,
            1.0F,
            // Pitch still rises slightly with draw power, as vanilla's bow does.
            0.92F + power * 0.16F
        );

        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        player.awardStat(Stats.ITEM_USED.get(this));
    }
}
