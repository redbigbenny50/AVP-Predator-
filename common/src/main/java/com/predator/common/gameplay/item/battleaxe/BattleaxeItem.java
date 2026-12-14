package com.predator.common.gameplay.item.battleaxe;

import com.predator.common.registry.init.PredatorTiers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * The yautja battleaxe: a two-handed veritanium-tier axe, 16 damage at 0.85 swings a second (the veritanium axe is 12
 * at 0.90). Every landed hit looks and sounds like a crit without the crit damage. Right click leaps and slams the
 * ground on landing, with a long cooldown. A yautja holding it gains the same bonus; its swing rate is set in
 * YautjaCombat.
 */
public class BattleaxeItem extends AxeItem {

    /** Attack damage added on top of the tier's. 1 (hand) + 5 (veritanium tier) + 10 = 16. */
    public static final float ATTACK_DAMAGE_BONUS = 10.0F;

    /** 0.85 swings a second: slower than an axe's 1.0 and the veritanium axe's 0.90. */
    public static final float ATTACK_SPEED = -3.15F;

    /** The slam's cooldown: 15 seconds. */
    public static int SLAM_COOLDOWN_TICKS = 300;

    public BattleaxeItem() {
        super(
            PredatorTiers.VERITANIUM,
            new Properties().attributes(createAttributes(PredatorTiers.VERITANIUM, ATTACK_DAMAGE_BONUS, ATTACK_SPEED)).fireResistant()
        );
    }

    /**
     * The slam: a leap, then the slam on landing, matched to the yautja's slam clip ({@link #LEAP_VELOCITY} peaks near
     * 1.37 blocks and lands after 12 ticks). The jump is applied on both sides, like a riptide trident, so it does not
     * rubber-band; the slam itself is server-only. Right click belongs to the slam, so the battleaxe is in
     * BLOCKS_GAUNTLET_FIRE.
     */
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        var stack = player.getItemInHand(hand);

        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(stack);
        }

        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        // From the ground only, so spamming it mid-air cannot climb.
        if (!player.onGround()) {
            return InteractionResultHolder.fail(stack);
        }

        var motion = player.getDeltaMovement();

        player.setDeltaMovement(motion.x, LEAP_VELOCITY, motion.z);
        player.hasImpulse = true;

        // The pose raises the axe from this moment (BattleaxeSlamPose). Stamped on both sides so the swinger's own view
        // responds at once.
        stack.set(com.predator.common.registry.init.PredatorDataComponents.BATTLEAXE_LEAP_AT.get(), level.getGameTime());

        if (!level.isClientSide) {
            PENDING_SLAMS.put(player.getUUID(), player.tickCount);
        }

        player.getCooldowns().addCooldown(this, SLAM_COOLDOWN_TICKS);

        // CONSUME, not SUCCESS: SUCCESS makes vanilla swing the arm. The slam pose is the motion.
        return InteractionResultHolder.consume(stack);
    }

    /**
     * Lands the slam when the leap comes down. Keyed to the player and the tick the leap began, since inventoryTick
     * runs for every stack the player carries.
     */
    @Override
    public void inventoryTick(
        @NotNull ItemStack stack,
        @NotNull Level level,
        @NotNull net.minecraft.world.entity.Entity entity,
        int slot,
        boolean selected
    ) {
        super.inventoryTick(stack, level, entity, slot, selected);

        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) {
            return;
        }

        // The hotbar index is also handed to the offhand stack (see PlasmaSwordItem.inventoryTick).
        selected = selected && player.getMainHandItem() == stack;

        playSelectionSound(stack, player, selected);

        if (!selected) {
            return;
        }

        var startedAt = PENDING_SLAMS.get(player.getUUID());

        if (startedAt == null) {
            return;
        }

        // A leap stamped by an earlier player object (relog or respawn mid-leap restarts tickCount at 0) can never
        // time out, and was lasting fall immunity while the axe was held: dropped.
        if (player.tickCount < startedAt) {
            PENDING_SLAMS.remove(player.getUUID());
            return;
        }

        var airborne = player.tickCount - startedAt;

        // A leap that never lands in time (off a cliff, into water) is abandoned, so it is not lasting fall immunity.
        // Checked before the landing: a leap left pending while another slot was held must not slam later, the next
        // time the axe is picked on the ground.
        if (airborne > MAX_AIRBORNE_TICKS) {
            PENDING_SLAMS.remove(player.getUUID());
            return;
        }

        // No fall damage from the leap itself.
        player.fallDistance = 0.0F;

        // The slam's swing sound, timed so its peak lands with the slam (see BattleaxeSounds). Played once.
        if (airborne == BattleaxeSounds.playerSlamSwingTick() && !player.onGround()) {
            BattleaxeSounds.playSlamSwing(player);
        }

        // A couple of ticks to leave the ground first, or the launch tick would count as a landing.
        if (airborne >= MIN_AIRBORNE_TICKS && player.onGround()) {
            PENDING_SLAMS.remove(player.getUUID());
            BattleaxeSlam.perform(serverLevel, player, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE));
            // The landing is stamped and the pose drives the axe down from raised (BattleaxeSlamPose); no swing.
            stack.set(com.predator.common.registry.init.PredatorDataComponents.BATTLEAXE_SLAM_AT.get(), level.getGameTime());

            return;
        }
    }

    /**
     * Makes every landed swing look and sound like a critical hit, using vanilla's Player.crit. hurtEnemy only runs for
     * a connecting swing, and it is skipped when vanilla already crit. No crit damage multiplier is added.
     */
    @Override
    public boolean hurtEnemy(
        @NotNull ItemStack stack,
        @NotNull net.minecraft.world.entity.LivingEntity target,
        @NotNull net.minecraft.world.entity.LivingEntity attacker
    ) {
        var hit = super.hurtEnemy(stack, target, attacker);

        // One of the three strike sounds on every connecting swing (see BattleaxeSounds).
        if (attacker instanceof Player && !attacker.level().isClientSide) {
            BattleaxeSounds.playPlayerStrike(attacker);
        }

        if (attacker instanceof Player player && !player.level().isClientSide && !(player.fallDistance > 0.0F && !player.onGround())) {
            player.crit(target);
            player.level()
                .playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_CRIT,
                    player.getSoundSource(),
                    1.0F,
                    1.0F
                );
        }

        return hit;
    }

    /** Stops an axe already in the hotbar announcing itself the moment a player logs in. */
    private static final int SELECTION_SOUND_GRACE_TICKS = 10;

    /**
     * Plays the equip sound on selecting the axe and the put-away sound on switching off it. The flag it writes is a
     * component change, but MixinItemInHandRenderer_MainHandKeep stops that re-equipping the arm.
     */
    private static void playSelectionSound(ItemStack stack, Player player, boolean selected) {
        var wasSelected = stack.getOrDefault(com.predator.common.registry.init.PredatorDataComponents.BATTLEAXE_WAS_SELECTED.get(), false);

        if (selected == wasSelected) {
            return;
        }

        stack.set(com.predator.common.registry.init.PredatorDataComponents.BATTLEAXE_WAS_SELECTED.get(), selected);

        if (player.tickCount > SELECTION_SOUND_GRACE_TICKS) {
            BattleaxeSounds.playEquip(player, selected);
        }
    }

    /** Upward launch of the leap: about 1.37 blocks high, 12 ticks in the air, matched to the yautja's slam clip. */
    public static double LEAP_VELOCITY = 0.44D;

    private static final int MIN_AIRBORNE_TICKS = 3;

    /** Two seconds. A leap still in the air after this is not landing on anything worth slamming. */
    private static final int MAX_AIRBORNE_TICKS = 40;

    /** Leaps in progress, server side: player -> the tick it launched. */
    private static final java.util.Map<java.util.UUID, Integer> PENDING_SLAMS = new java.util.HashMap<>();

    /** Forgets every pending leap when the server stops. */
    public static void clear() {
        PENDING_SLAMS.clear();
    }

    /** No log stripping: right click is the slam, so PASS hands the click on to {@link #use}. */
    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        return InteractionResult.PASS;
    }
}
