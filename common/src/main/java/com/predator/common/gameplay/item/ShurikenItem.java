package com.predator.common.gameplay.item;

import com.predator.common.gameplay.entity.projectile.ShurikenProjectile;
import com.predator.common.gameplay.whip.WhipCord;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class ShurikenItem extends Item {

    /** How far the shuriken's sounds wander from their recorded pitch. Matches the disc's and the whip's. */
    private static final float SOUND_PITCH_SPREAD = 0.12F;

    /** Stops a hotbar of shuriken announcing themselves the moment a player logs in. */
    private static final int EQUIP_SOUND_GRACE_TICKS = 10;

    /** Whether each player had a shuriken in hand at their last tick (server side). */
    private static final java.util.Map<Player, Held> HELD = new java.util.WeakHashMap<>();

    private record Held(
        int tick,
        boolean held
    ) {}

    /** The equip sound plays on the change only, not every inventoryTick, like the whip's and the disc's. */
    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);

        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }

        // Old saves carried an in-hand marker on the stack itself. It kept picked-up and returned shurikens from
        // merging
        // into the held stack, so it is cleared; whether one is in hand is now kept per player instead.
        if (stack.has(PredatorDataComponents.SHURIKEN_WAS_SELECTED.get())) {
            stack.remove(PredatorDataComponents.SHURIKEN_WAS_SELECTED.get());
        }

        // Every shuriken stack the player carries ticks, so the check is per player, once a tick. "selected" is not
        // "in the main hand" (Inventory.tick passes it by index for every compartment), so the main hand is read.
        var now = player.tickCount;
        var last = HELD.get(player);

        if (last != null && last.tick == now) {
            return;
        }

        selected = player.getMainHandItem().getItem() instanceof ShurikenItem;
        // A gap means no shuriken was carried for a while: nothing was in hand.
        var wasSelected = last != null && last.tick >= now - 1 && last.held;
        HELD.put(player, new Held(now, selected));

        if (selected == wasSelected) {
            return;
        }

        if (selected && player.tickCount > EQUIP_SOUND_GRACE_TICKS) {
            level.playSound(
                null,
                player.blockPosition(),
                PredatorSoundEvents.SHURIKEN_EQUIP.get(),
                SoundSource.PLAYERS,
                0.9F,
                WhipCord.variedPitch(level.getRandom(), SOUND_PITCH_SPREAD * 0.5F)
            );
        }
    }

    public ShurikenItem() {
        // Stacks like ammo.
        super(new Properties().stacksTo(16));
    }

    /**
     * The wind-up pose while charging (the default, NONE, shows nothing). SPEAR, not BOW: the arm cocks back over the
     * shoulder and holds there, where BOW draws toward the face.
     */
    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.SPEAR;
    }

    /**
     * Clicks once, client-side, on the tick the throw reaches full power: an audible ready cue, since a shuriken has no
     * pull textures like a bow.
     */
    @Override
    public void onUseTick(
        @NotNull Level level,
        @NotNull LivingEntity entity,
        @NotNull ItemStack stack,
        int remainingUseDuration
    ) {
        if (!level.isClientSide || !(entity instanceof Player player)) {
            return;
        }

        var charge = getUseDuration(stack, entity) - remainingUseDuration;

        if (charge != FULL_CHARGE_TICKS) {
            return;
        }

        // Full charge: the ready cue. Only reached when the draw actually completes. The client level plays a sound
        // only
        // when the player passed is the local player (null is dropped), so this is the thrower's own cue.
        level.playSound(
            player,
            player.blockPosition(),
            PredatorSoundEvents.SHURIKEN_CHARGE_END.get(),
            SoundSource.PLAYERS,
            1.0F,
            WhipCord.variedPitch(level.getRandom(), SOUND_PITCH_SPREAD * 0.5F)
        );
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return 72000;
    }

    @Override
    public void releaseUsing(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity livingEntity, int timeCharged) {
        int i = this.getUseDuration(stack, livingEntity) - timeCharged;
        float powerForTime = getPowerForTime(i);
        if (powerForTime > 0.1 && livingEntity instanceof Player player && !player.getCooldowns().isOnCooldown(this)) {
            player.getCooldowns().addCooldown(this, 5);
            // The throwing sound; the pitch wanders, as the disc's and whip's do, since shuriken are thrown in quick
            // succession.
            level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                PredatorSoundEvents.SHURIKEN_THROW.get(),
                SoundSource.PLAYERS,
                1.0F,
                WhipCord.variedPitch(level.getRandom(), SOUND_PITCH_SPREAD)
            );

            if (!level.isClientSide) {
                var shurikenItemEntity = new ShurikenProjectile(level, player);
                // A single-count copy, or the projectile would carry (and drop) the whole stack.
                var thrown = stack.copy();
                thrown.setCount(1);
                // Without the in-hand marker, or the blade comes back apart from the rest and won't stack with them.
                thrown.remove(PredatorDataComponents.SHURIKEN_WAS_SELECTED.get());
                shurikenItemEntity.setItem(thrown);
                shurikenItemEntity.setOwner(player);
                shurikenItemEntity.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, powerForTime * 6.5F, 1.0F);
                level.addFreshEntity(shurikenItemEntity);
            }
            player.awardStat(Stats.ITEM_USED.get(this));
            if (!player.getAbilities().instabuild)
                stack.shrink(1);
        }

        super.releaseUsing(stack, level, livingEntity, timeCharged);
    }

    /**
     * Ticks to a full-power throw. Must match {@link #getPowerForTime}, which divides by 20 and clamps at 1, or the
     * ready cue drifts out of step.
     */
    private static final int FULL_CHARGE_TICKS = 20;

    public static float getPowerForTime(int charge) {
        var normalizedCharge = charge / 20.0F;
        normalizedCharge = (normalizedCharge * normalizedCharge + normalizedCharge * 2.0F) / 3.0F;
        if (normalizedCharge > 1.0F)
            normalizedCharge = 1.0F;
        return normalizedCharge;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        var itemStack = player.getItemInHand(hand);
        player.startUsingItem(hand);

        // The charge sound plays at the start: the clip is about as long as the 1 s draw.
        level.playSound(
            null,
            player.blockPosition(),
            PredatorSoundEvents.SHURIKEN_CHARGE.get(),
            SoundSource.PLAYERS,
            1.0F,
            WhipCord.variedPitch(level.getRandom(), SOUND_PITCH_SPREAD * 0.5F)
        );
        return InteractionResultHolder.consume(itemStack);
    }
}
