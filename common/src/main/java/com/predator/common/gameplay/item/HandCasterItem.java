package com.predator.common.gameplay.item;

import com.predator.common.gameplay.entity.living.yautja.caster.PlasmaCaster;
import com.predator.common.gameplay.entity.projectile.PlasmaBoltProjectile;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The hand caster: the plasma caster for players, with the same bolt and charge. Hold to charge (sparks the whole
 * time), release to fire at the reticle; released early it fires weaker, before {@link #MIN_CHARGE_TICKS} not at all.
 * {@link #MAX_SHOTS} shots; only when empty does a press spend a plasma core to reload. A stack with no shot count is
 * full. Everything runs on the server; the client only reports press and release (C2SHandCasterPayload).
 */
public class HandCasterItem extends Item {

    /** Shots per plasma core. */
    public static final int MAX_SHOTS = 64;

    /** The plasma caster's own charge. */
    public static final int CHARGE_TICKS = PlasmaCaster.CHARGE_TICKS;

    /** Released sooner than this, it fizzles: no shot, nothing spent. */
    public static final int MIN_CHARGE_TICKS = 8;

    /** Shortest gap between shots. */
    public static final int FIRE_COOLDOWN_TICKS = 10;

    /** How long a reload takes. */
    public static final int RELOAD_TICKS = 30;

    /** How far the reticle is followed for aiming. */
    private static final double AIM_RANGE = 64.0D;

    /**
     * Players charging right now: when the charge began and which caster stack is charging. Server only. Any change of
     * caster drops the charge, so swapping casters mid-charge cannot fire uncharged at full power.
     */
    private static final Map<UUID, Charge> CHARGING = new HashMap<>();

    /**
     * One charge in progress.
     *
     * @param startTick game time the button went down
     * @param caster    the hand caster stack being charged - the same object while it stays in the hand
     */
    private record Charge(
        long startTick,
        ItemStack caster
    ) {}

    // ----------------------------------------------------------------------------- the Wolf's caster

    /**
     * Marker tag of the Wolf's caster from a test build; stacks carrying it still count. The real item is
     * {@code avp_predator:wolf_hand_caster}, with half the charge time and +50% damage to every xenomorph (avp_alien,
     * Gigeresque, Ovomorphosis).
     */
    public static final String CHAMPION_TAG = "AvpChampionCaster";

    public static final String WOLF = "wolf";

    /** Wolf's caster vs xenomorphs, on top of the caster's own 2x against avp_alien xenos and bosses. */
    public static final float WOLF_XENO_MULTIPLIER = 1.5F;

    /** Wolf's caster charge time scale. */
    public static final float WOLF_CHARGE_SCALE = 0.5F;

    /** {@return true if this stack is the Wolf's caster} */
    public static boolean isWolfCaster(ItemStack stack) {
        if (stack.is(PredatorItems.WOLF_HAND_CASTER.get())) {
            return true;
        }

        var data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);

        // Read only, so no copy: the charge and the tooltip ask this often.
        return data != null && WOLF.equals(data.getUnsafe().getString(CHAMPION_TAG));
    }

    /** {@return a new, fully charged Wolf caster} */
    public static ItemStack createWolfCaster() {
        return new ItemStack(PredatorItems.WOLF_HAND_CASTER.get());
    }

    public HandCasterItem(Properties properties) {
        super(properties.stacksTo(1).fireResistant());
    }

    /** {@return shots left} No component means full, so a fresh or dropped hand caster is loaded. */
    public static int shots(ItemStack stack) {
        return stack.getOrDefault(PredatorDataComponents.HAND_CASTER_SHOTS.get(), MAX_SHOTS);
    }

    // ---------------------------------------------------------------- what the client asks for

    /** The button went down. Empty: try to reload instead. Otherwise begin charging. */
    public static void startCharge(Player player) {
        var stack = player.getMainHandItem();

        if (!(stack.getItem() instanceof HandCasterItem) || player.getCooldowns().isOnCooldown(stack.getItem())) {
            return;
        }

        var level = player.level();

        if (shots(stack) <= 0) {
            reload(player, stack);

            return;
        }

        CHARGING.put(player.getUUID(), new Charge(level.getGameTime(), stack));
        broadcastCharge(player, true);
        // The charge sound (the length of a full charge); each client starts the hold loop once it ends
        // (CasterChargeLoopSounds).
        level.playSound(null, player.blockPosition(), PredatorSoundEvents.HAND_CASTER_CHARGE.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
    }

    /**
     * Furthest a reported barrel tip may be from the shooter's eyes. The real one is well under 1.5 blocks; anything
     * further falls back to the server's own muzzle.
     */
    private static final double MAX_TIP_DISTANCE = 2.5D;

    /**
     * The button came up: fire, as hard as it was charged - from the barrel tip the shooter's client saw, when it sent
     * one and it is within {@link #MAX_TIP_DISTANCE} of their eyes (so a modified client cannot fire from elsewhere).
     */
    public static void release(Player player, @org.jetbrains.annotations.Nullable Vec3 reportedTip) {
        var tip = reportedTip != null && reportedTip.distanceToSqr(player.getEyePosition()) <= MAX_TIP_DISTANCE * MAX_TIP_DISTANCE
            ? reportedTip
            : null;

        releaseAt(player, tip);
    }

    private static void releaseAt(Player player, @org.jetbrains.annotations.Nullable Vec3 tip) {
        var charge = CHARGING.remove(player.getUUID());

        broadcastCharge(player, false);
        var stack = player.getMainHandItem();

        // Only the caster that was charged may fire.
        if (
            charge == null || charge.caster() != stack || !(stack.getItem() instanceof HandCasterItem)
                || !(player.level() instanceof ServerLevel level)
        ) {
            return;
        }

        var held = level.getGameTime() - charge.startTick();

        if (held < MIN_CHARGE_TICKS) {
            return;
        }

        fire(level, player, stack, Math.min(1.0F, (float) held / chargeTicks(stack, player)), tip);
    }

    /** Let go of the item, switched away, opened a screen: the charge is dropped, nothing fired or spent. */
    public static void cancel(Player player) {
        CHARGING.remove(player.getUUID());
        broadcastCharge(player, false);
    }

    /** A player logging out mid-charge leaves no entry behind (it holds their caster stack). */
    public static void forget(Player player) {
        if (CHARGING.remove(player.getUUID()) != null) {
            broadcastCharge(player, false);
        }
    }

    /** Forgets every charge when the server stops, so none carries into the next single-player world. */
    public static void clear() {
        CHARGING.clear();
    }

    /**
     * Registered against {@code onPlayerStartTrackingEntity}. Sends a player's charge state to someone who comes into
     * range, so a watcher who left mid-charge and missed the stop does not keep drawing the raised arm.
     */
    public static void onStartTracking(Entity tracked, Player observer) {
        if (!(observer instanceof net.minecraft.server.level.ServerPlayer serverObserver) || !(tracked instanceof Player)) {
            return;
        }

        com.predator.Predator.MOD.networking()
            .sendToClient(
                serverObserver,
                new com.predator.common.network.packet.S2CCasterChargePayload(
                    tracked.getId(),
                    CHARGING.containsKey(tracked.getUUID())
                )
            );
    }

    /**
     * Tells everyone who can see this player that the caster started or stopped charging, for the third-person arm
     * pose. Sent only from the places that write {@code CHARGING}, two edges per shot.
     */
    private static void broadcastCharge(Player player, boolean charging) {
        if (player.level().isClientSide) {
            return;
        }

        com.predator.Predator.MOD.networking()
            .sendToAllClientsTrackingEntity(
                player,
                new com.predator.common.network.packet.S2CCasterChargePayload(player.getId(), charging)
            );
    }

    // ---------------------------------------------------------------- the server's side of it

    /**
     * Reloads an empty caster from a plasma core. Public and stack-based so the shoulder caster (a hand caster in the
     * gauntlet) reloads the same way.
     *
     * @param player the player, whose inventory supplies the plasma core
     * @param stack  the empty caster
     * @return whether it was reloaded
     */
    public static boolean reload(Player player, ItemStack stack) {
        var level = player.level();

        if (!player.getAbilities().instabuild) {
            var inventory = player.getInventory();
            var core = -1;

            for (var slot = 0; slot < inventory.getContainerSize(); slot++) {
                if (inventory.getItem(slot).is(PredatorItems.PLASMA_CORE.get())) {
                    core = slot;

                    break;
                }
            }

            if (core < 0) {
                level.playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6F, 1.4F);
                player.displayClientMessage(Component.translatable("item.avp_predator.hand_caster.no_core"), true);

                return false;
            }

            inventory.getItem(core).shrink(1);
        }

        stack.set(PredatorDataComponents.HAND_CASTER_SHOTS.get(), MAX_SHOTS);
        player.getCooldowns().addCooldown(stack.getItem(), RELOAD_TICKS);
        level.playSound(null, player.blockPosition(), PredatorSoundEvents.HAND_CASTER_RELOAD.get(), SoundSource.PLAYERS, 0.9F, 1.0F);

        return true;
    }

    /**
     * The full-charge time for this caster: 2 s, less 0.25 s per Quick Charge level (vanilla's crossbow rule), halved
     * for the Wolf's caster, never below the minimum hold. Both sides read it, so the shot and the sparks agree.
     */
    public static int chargeTicks(ItemStack stack, net.minecraft.world.entity.LivingEntity holder) {
        var seconds = net.minecraft.world.item.enchantment.EnchantmentHelper.modifyCrossbowChargingTime(
            stack,
            holder,
            CHARGE_TICKS / 20.0F
        );
        // The Wolf's caster charges in half the time, Quick Charge included.
        if (isWolfCaster(stack)) {
            seconds *= WOLF_CHARGE_SCALE;
        }

        return Math.max(MIN_CHARGE_TICKS, Math.round(seconds * 20.0F));
    }

    private static int enchantmentLevel(
        ServerLevel level,
        ItemStack stack,
        net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key
    ) {
        return level.registryAccess()
            .lookup(net.minecraft.core.registries.Registries.ENCHANTMENT)
            .flatMap(registry -> registry.get(key))
            .map(holder -> net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(holder, stack))
            .orElse(0);
    }

    /**
     * Enchantable like a bow (Power, Punch, Flame) plus Quick Charge. MixinEnchantment_HandCasterEnchantments refuses
     * Infinity and allows Quick Charge; Mending never applies since there is no durability.
     */
    @Override
    public boolean isEnchantable(@org.jetbrains.annotations.NotNull ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return 1;
    }

    private static void fire(
        ServerLevel level,
        Player player,
        ItemStack stack,
        float charge,
        @org.jetbrains.annotations.Nullable Vec3 tip
    ) {
        fireBolt(
            level,
            player,
            stack,
            charge,
            unobstructedMuzzle(level, player, tip != null ? tip : muzzlePosition(player)),
            aimPoint(player)
        );
    }

    /**
     * The bolt's start point, or the shooter's eyes when a block lies between the eyes and it. Pressed against a wall,
     * both the reported barrel tip and the server's own muzzle can sit past the wall's face; a bolt started there would
     * fly back into the wall and explode on its far side.
     */
    public static Vec3 unobstructedMuzzle(ServerLevel level, Entity shooter, Vec3 muzzle) {
        var eye = shooter.getEyePosition();
        var hit = level.clip(
            new net.minecraft.world.level.ClipContext(
                eye,
                muzzle,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                shooter
            )
        );

        return hit.getType() == HitResult.Type.MISS ? muzzle : eye;
    }

    /**
     * Fires one bolt: damage, enchantments, sound, flash, shot count and cooldown of a hand-caster shot. Shared with
     * the shoulder caster, which fires the same bolt from its own muzzle at its own target.
     *
     * @param level  the level
     * @param player who fires
     * @param stack  the caster - its enchantments are read and its shot count spent
     * @param charge 0 to 1
     * @param muzzle where the bolt starts
     * @param aimAt  the point it flies toward
     */
    public static void fireBolt(ServerLevel level, Player player, ItemStack stack, float charge, Vec3 muzzle, Vec3 aimAt) {
        var bolt = new PlasmaBoltProjectile(level, player);

        // Damage scales from half to the caster's full bolt with the charge; Power adds 10% per level, and Punch and
        // Flame ride the bolt (PlasmaBoltProjectile).
        var power = enchantmentLevel(level, stack, net.minecraft.world.item.enchantment.Enchantments.POWER);
        bolt.setDamageOverride(PlasmaCaster.BOLT_DAMAGE * (0.5F + 0.5F * charge) * (1.0F + 0.1F * power));
        bolt.setEnchantments(
            enchantmentLevel(level, stack, net.minecraft.world.item.enchantment.Enchantments.PUNCH),
            enchantmentLevel(level, stack, net.minecraft.world.item.enchantment.Enchantments.FLAME)
        );
        // Hand caster bolts explode on hitting a mob or block; the yautja's caster never does.
        bolt.setExplosive(true);

        // The Wolf's caster: +50% against every xenomorph (avp_alien, Gigeresque, Ovomorphosis).
        if (isWolfCaster(stack)) {
            bolt.setXenoBonus(WOLF_XENO_MULTIPLIER);
        }

        bolt.setPos(muzzle.x, muzzle.y, muzzle.z);
        bolt.launch(aimAt.subtract(muzzle), PlasmaCaster.BOLT_SPEED);
        level.addFreshEntity(bolt);
        PlasmaCaster.spawnMuzzleFlash(level, muzzle);
        level.playSound(null, player.blockPosition(), PredatorSoundEvents.HAND_CASTER_FIRE.get(), SoundSource.PLAYERS, 1.0F, 1.1F);

        if (!player.getAbilities().instabuild) {
            stack.set(PredatorDataComponents.HAND_CASTER_SHOTS.get(), shots(stack) - 1);
        }

        // The renderer plays "handcaster.fire" when this is recent. A time, not a counter: a changed component arrives
        // as a new ItemStack, so a per-object "last count seen" would never change.
        stack.set(PredatorDataComponents.HAND_CASTER_FIRED_AT.get(), level.getGameTime());
        player.getCooldowns().addCooldown(stack.getItem(), FIRE_COOLDOWN_TICKS);
    }

    /**
     * The point under the crosshair (first entity or block out to {@link #AIM_RANGE}), so a bolt leaving the barrel
     * beside the eye still lands on what the reticle covers.
     */
    public static Vec3 aimPoint(Player player) {
        var eye = player.getEyePosition();
        var far = eye.add(player.getLookAngle().scale(AIM_RANGE));
        var block = player.pick(AIM_RANGE, 1.0F, false);
        var end = block.getType() == HitResult.Type.MISS ? far : block.getLocation();
        var entity = ProjectileUtil.getEntityHitResult(
            player,
            eye,
            end,
            player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0D),
            candidate -> !candidate.isSpectator() && candidate.isPickable(),
            eye.distanceToSqr(end)
        );

        return entity != null ? entity.getLocation() : end;
    }

    /**
     * Roughly where the barrel is as other players see it, from the body's facing. Used for others' sparks and when the
     * holder's client sent no tip; the holder uses the exact tip from the renderer (HandCasterClient).
     */
    public static Vec3 muzzlePosition(Player player) {
        var yaw = Math.toRadians(player.yBodyRot);
        var forward = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        var right = new Vec3(-forward.z, 0.0D, forward.x);
        var side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0D : -1.0D;

        return player.position().add(0.0D, 0.95D, 0.0D).add(right.scale(0.36D * side)).add(forward.scale(0.55D));
    }

    /** The plasma caster's charge colour. */
    private static final org.joml.Vector3f CHARGE_BLUE = new org.joml.Vector3f(0.42F, 0.78F, 1.0F);

    /**
     * The charge sparks, sent to every player except the holder, who draws their own at the true barrel tip
     * (HandCasterClient).
     */
    public static void sendChargeSparksToOthers(ServerLevel level, Player holder, Vec3 at, float progress) {
        var spread = 0.16D - (0.16D - 0.05D) * progress;
        var count = 1 + Math.round(progress * 2.0F);
        var dust = new net.minecraft.core.particles.DustParticleOptions(CHARGE_BLUE, 0.4F + progress * 0.2F);

        for (var viewer : level.players()) {
            if (viewer == holder) {
                continue;
            }

            level.sendParticles(viewer, dust, false, at.x, at.y, at.z, count, spread, spread, spread, 0.0D);
            level.sendParticles(
                viewer,
                net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                false,
                at.x,
                at.y,
                at.z,
                1,
                spread,
                spread,
                spread,
                0.0D
            );

            if (progress > 0.6F) {
                level.sendParticles(
                    viewer,
                    net.minecraft.core.particles.ParticleTypes.END_ROD,
                    false,
                    at.x,
                    at.y,
                    at.z,
                    1,
                    0.1D,
                    0.1D,
                    0.1D,
                    0.0D
                );
            }
        }
    }

    /**
     * Draws the charge sparks every tick held, tightening as it charges and still sparkling once full. Also drops a
     * charge the player walked away from (switched item, died).
     */
    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean selected) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) {
            return;
        }

        // "selected" is not "in the main hand": Inventory.tick passes selected for every compartment whose index
        // matches the hotbar slot (offhand and armour too). Identity against the main hand is the real test.
        selected = selected && player.getMainHandItem() == stack;

        playSelectionSound(stack, level, player, selected);

        var charge = CHARGING.get(player.getUUID());

        if (charge == null) {
            return;
        }

        // CHARGING is keyed by player and every carried caster runs this, so don't cancel on !selected; drop the charge
        // only when the charging caster is no longer the one in the main hand.
        if (player.getMainHandItem() != charge.caster()) {
            cancel(player);

            return;
        }

        // Only the charging caster itself goes on to draw the sparks.
        if (!selected) {
            return;
        }

        if (!player.isAlive()) {
            cancel(player);

            return;
        }

        var progress = Math.min(1.0F, (float) (level.getGameTime() - charge.startTick()) / chargeTicks(stack, player));

        sendChargeSparksToOthers(serverLevel, player, muzzlePosition(player), progress);
    }

    /** Stops a caster in the hotbar playing its selection sound the moment a player logs in. */
    private static final int SELECTION_SOUND_GRACE_TICKS = 10;

    /**
     * The selection sound, played forwards when taken out and reversed when put away, on the change of selection.
     */
    private static void playSelectionSound(ItemStack stack, Level level, Player player, boolean selected) {
        var wasSelected = stack.getOrDefault(PredatorDataComponents.HAND_CASTER_WAS_SELECTED.get(), false);

        if (selected == wasSelected) {
            return;
        }

        stack.set(PredatorDataComponents.HAND_CASTER_WAS_SELECTED.get(), selected);

        if (player.tickCount <= SELECTION_SOUND_GRACE_TICKS) {
            return;
        }

        level.playSound(
            null,
            player.blockPosition(),
            selected ? PredatorSoundEvents.CASTER_DEPLOY.get() : PredatorSoundEvents.CASTER_RETRACT.get(),
            SoundSource.PLAYERS,
            0.8F,
            1.0F
        );
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack stack,
        @NotNull TooltipContext context,
        @NotNull List<Component> tooltip,
        @NotNull TooltipFlag flag
    ) {
        tooltip.add(Component.translatable("item.avp_predator.hand_caster.shots", shots(stack), MAX_SHOTS).withStyle(ChatFormatting.GRAY));

        if (isWolfCaster(stack)) {
            tooltip.add(Component.translatable("item.avp_predator.hand_caster.wolf.xeno").withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("item.avp_predator.hand_caster.wolf.charge").withStyle(ChatFormatting.GOLD));
        }
    }
}
