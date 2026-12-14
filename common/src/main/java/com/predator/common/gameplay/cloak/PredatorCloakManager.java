package com.predator.common.gameplay.cloak;

import com.predator.Predator;
import com.predator.common.gameplay.effect.PredatorMud;
import com.predator.common.gameplay.item.CloakingDeviceItem;
import com.predator.common.gameplay.item.GauntletItem;
import com.predator.common.gameplay.menu.GauntletContents;
import com.predator.common.network.packet.S2CCloakStatePayload;
import com.predator.common.network.packet.S2CMudStatePayload;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.PredatorMobEffects;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorItems;
import com.predator.common.registry.tag.PredatorDamageTypeTags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-authoritative cloak runtime: which entities are cloaked, absorbed damage, the melee-reveal window and the
 * overload cooldown, pushed to tracking clients. The state is transient; a player is cloaked only while a cloaking
 * device is in their inventory, and the on/off flag and cooldown are stored on the device itself.
 */
public final class PredatorCloakManager {

    /** How soon after joining a device saved switched on is still trusted as the player's own relog. */
    private static final int RELOG_RESTORE_TICKS = 200;

    private static final Map<UUID, Runtime> RUNTIMES = new HashMap<>();

    private PredatorCloakManager() {
        throw new UnsupportedOperationException();
    }

    /** Per-player throttle for the device-less scan path - see the note in {@code tickPlayer}. */
    private static final java.util.Map<java.util.UUID, Integer> NO_DEVICE_NEXT_SCAN = new java.util.HashMap<>();

    /** One second: past the join window in which a payload can be lost. */
    private static final int RESYNC_DELAY_TICKS = 20;

    private static final class Runtime {

        private boolean cloaked;

        private int resyncAtTick;

        private float absorbedDamage;

        private int revealUntilTick;

        private int cooldownUntilTick;

        private int lastOverloadMessageTick;

        private int continuousWetTicks;

        private int wetGraceTicks;

        private boolean broadcastState;

        /** Entity id the runtime was last seen under. Ids change on every login, so a mismatch means a new session. */
        private int lastEntityId = -1;

        /**
         * Dimension the player was last ticked in. The client throws away every cloak state when it changes level
         * (portal or respawn elsewhere), its own included, so a change queues the same resend as a login.
         */
        @Nullable
        private net.minecraft.resources.ResourceKey<Level> lastDimension;
    }

    public static boolean isCloaked(@Nullable LivingEntity entity) {
        if (entity == null) {
            return false;
        }

        var runtime = RUNTIMES.get(entity.getUUID());
        return runtime != null && runtime.cloaked;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Per-tick sweep
    // ---------------------------------------------------------------------------------------------------------------

    /** Registered against {@code preLevelTick}. One pass over the level's players. */
    public static void tickLevel(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        var now = serverLevel.getServer().getTickCount();

        for (var player : serverLevel.players()) {
            tickPlayer(player, now);
        }

        // Mobs still hunting a wearer who has just re-cloaked, walking to where they last saw them.
        PredatorCloakLostTrack.tick(serverLevel);
    }

    private static void tickPlayer(ServerPlayer player, int now) {
        var runtime = RUNTIMES.get(player.getUUID());

        // RUNTIMES is static and survives leaving a singleplayer world, so a relog would find the old session's entry
        // and skip the restore. A changed entity id marks a new session.
        if (runtime != null && runtime.lastEntityId != player.getId()) {
            RUNTIMES.remove(player.getUUID());
            runtime = null;
        }

        if (runtime == null) {
            // No runtime means no device was found yet. Throttle the two inventory sweeps to once a second per
            // device-less player; toggling the device creates the runtime directly, so only the login restore waits.
            var nextScanTick = NO_DEVICE_NEXT_SCAN.get(player.getUUID());

            if (nextScanTick != null && now < nextScanTick) {
                return;
            }

            // Fresh login: restore the overload first, or relogging would clear it.
            var storedCooldownTicks = storedCooldownRemaining(player);

            if (storedCooldownTicks > 0) {
                var restored = RUNTIMES.computeIfAbsent(player.getUUID(), uuid -> new Runtime());
                restored.lastEntityId = player.getId();
                restored.cooldownUntilTick = now + storedCooldownTicks;
                restored.resyncAtTick = now + RESYNC_DELAY_TICKS;
                restored.lastOverloadMessageTick = 0;
                player.getCooldowns().addCooldown(PredatorItems.CLOAKING_DEVICE.get(), storedCooldownTicks);
                setStoredActivation(player, false);
                return;
            }

            // A device left switched on is only taken as on just after joining (a relog while cloaked). One dropped or
            // stashed while on and picked up later, by anyone, comes back off; before, it cloaked whoever picked it
            // up, skipping the toggle and its cooldown.
            if (storedActivation(player) && player.tickCount > RELOG_RESTORE_TICKS) {
                setStoredActivation(player, false);
            }

            if (storedActivation(player)) {
                var restored = RUNTIMES.computeIfAbsent(player.getUUID(), uuid -> new Runtime());
                restored.lastEntityId = player.getId();
                restored.resyncAtTick = now + RESYNC_DELAY_TICKS;
                setCloaked(player, restored, true);
                NO_DEVICE_NEXT_SCAN.remove(player.getUUID());
                return;
            }

            NO_DEVICE_NEXT_SCAN.put(player.getUUID(), now + 20);
            return;
        }

        NO_DEVICE_NEXT_SCAN.remove(player.getUUID());

        var dimension = player.level().dimension();

        if (runtime.lastDimension != dimension) {
            if (runtime.lastDimension != null && runtime.resyncAtTick == 0) {
                runtime.resyncAtTick = now + RESYNC_DELAY_TICKS;
            }

            runtime.lastDimension = dimension;
        }

        // Re-send the state a second after login or a dimension change, to the player and everyone tracking them:
        // payloads sent in the first ticks can be missed, and a level change clears the player's own client cache.
        // The tracking send already includes the player itself on both loaders.
        if (runtime.resyncAtTick != 0 && now >= runtime.resyncAtTick) {
            runtime.resyncAtTick = 0;
            var resync = new S2CCloakStatePayload(player.getId(), runtime.cloaked);
            Predator.MOD.networking().sendToAllClientsTrackingEntity(player, resync);
        }

        // The device must still be somewhere in the player's own inventory. Dropping it or stashing it kills the field.
        if (runtime.cloaked && !hasDevice(player)) {
            setCloaked(player, runtime, false);
            message(player, Component.translatable("message.avp_predator.cloak.deactivated").withStyle(ChatFormatting.AQUA));
        }

        // Long soaking burns the device out; the counter only resets after being dry for a while.
        if (runtime.cloaked && player.isInWaterOrRain()) {
            runtime.wetGraceTicks = PredatorCloak.WATER_GRACE_TICKS;
            runtime.continuousWetTicks++;

            if (runtime.continuousWetTicks >= PredatorCloak.WATER_TOLERANCE_TICKS) {
                setCloaked(player, runtime, false);
                startCooldown(player, runtime, now);
                return;
            }
        } else if (runtime.wetGraceTicks > 0) {
            // Count down a grace period rather than resetting at once, so hopping in and out of water cannot dodge the
            // limit. The counter resets after WATER_GRACE_TICKS continuously dry.
            runtime.wetGraceTicks--;
            runtime.continuousWetTicks++;
        } else {
            runtime.continuousWetTicks = 0;
        }

        // The melee-reveal window expired: the field comes back on its own with no cooldown.
        if (!runtime.cloaked && runtime.revealUntilTick > 0 && now >= runtime.revealUntilTick) {
            runtime.revealUntilTick = 0;

            if (hasDevice(player) && now >= runtime.cooldownUntilTick) {
                setCloaked(player, runtime, true);
            }
        }

        if (runtime.cooldownUntilTick > now) {
            if (now - runtime.lastOverloadMessageTick >= PredatorCloak.OVERLOAD_MESSAGE_INTERVAL_TICKS) {
                runtime.lastOverloadMessageTick = now;
                var seconds = Math.max(1, (runtime.cooldownUntilTick - now) / 20);
                message(
                    player,
                    Component.translatable("message.avp_predator.cloak.overloaded")
                        .append(Component.literal(" (" + seconds + "s)"))
                        .withStyle(ChatFormatting.RED)
                );
            }
        }

        if (!runtime.cloaked && runtime.revealUntilTick == 0 && runtime.cooldownUntilTick <= now && !hasDevice(player)) {
            RUNTIMES.remove(player.getUUID());
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Player actions
    // ---------------------------------------------------------------------------------------------------------------

    /** Left-click while holding the device. Toggles the field, or refuses and explains why. */
    public static void toggle(ServerPlayer player) {
        var now = player.server.getTickCount();
        var runtime = RUNTIMES.computeIfAbsent(player.getUUID(), uuid -> new Runtime());
        runtime.lastEntityId = player.getId();

        if (runtime.cloaked) {
            setCloaked(player, runtime, false);
            startCooldown(player, runtime, now);
            return;
        }

        if (now < runtime.cooldownUntilTick) {
            runtime.lastOverloadMessageTick = 0;
            return;
        }

        if (!hasDevice(player)) {
            return;
        }

        runtime.absorbedDamage = 0.0F;
        runtime.revealUntilTick = 0;
        runtime.continuousWetTicks = 0;
        setStoredCooldown(player, 0L);
        setCloaked(player, runtime, true);
        message(player, Component.translatable("message.avp_predator.cloak.activated").withStyle(ChatFormatting.AQUA));
        player.level()
            .playSound(null, player.blockPosition(), PredatorSoundEvents.CLOAK_ON.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
    }

    /**
     * A melee connection drops the field for {@link PredatorCloak#MELEE_REVEAL_TICKS}, then it re-engages for free.
     * Ranged attacks deliberately do not trigger this.
     */
    public static void onMeleeHit(LivingEntity attacker) {
        var runtime = RUNTIMES.get(attacker.getUUID());

        if (runtime == null || !runtime.cloaked) {
            return;
        }

        if (!(attacker.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        runtime.revealUntilTick = serverLevel.getServer().getTickCount() + PredatorCloak.MELEE_REVEAL_TICKS;

        // Players carry the action-bar line and the device component; mobs need only the flag and the broadcast.
        if (attacker instanceof ServerPlayer serverPlayer) {
            setCloaked(serverPlayer, runtime, false);
            return;
        }

        setCloakedInternal(attacker, runtime, false);
    }

    /**
     * Damage absorption. Once {@link PredatorCloak#DAMAGE_BREAK_THRESHOLD} (four hearts) is absorbed the field
     * collapses and the overload cooldown starts. Damage types in {@code avp_predator:cloak_ignores} never count.
     */
    public static void onDamaged(LivingEntity entity, DamageSource source, float amount) {
        if (amount <= 0.0F) {
            return;
        }

        var runtime = RUNTIMES.get(entity.getUUID());

        if (runtime == null || !runtime.cloaked) {
            return;
        }

        if (source.is(PredatorDamageTypeTags.CLOAK_IGNORES)) {
            return;
        }

        runtime.absorbedDamage += amount;

        if (runtime.absorbedDamage < PredatorCloak.DAMAGE_BREAK_THRESHOLD) {
            return;
        }

        if (entity instanceof ServerPlayer player) {
            setCloaked(player, runtime, false);
            startCooldown(player, runtime, player.server.getTickCount());
            return;
        }

        // Non-player wearers take the same four-heart break, minus the player-only trimmings.
        setCloakedInternal(entity, runtime, false);
        runtime.absorbedDamage = 0.0F;

        if (entity.level() instanceof ServerLevel serverLevel) {
            runtime.cooldownUntilTick = serverLevel.getServer().getTickCount() + PredatorCloak.COOLDOWN_TICKS;
        }
    }

    /**
     * Forgets every wearer when the server stops. The deadlines are server tick counts, which restart at 0 in the next
     * world, so a yautja that had fired or overloaded would refuse to cloak for as long as the last session ran.
     */
    public static void clear() {
        RUNTIMES.clear();
        NO_DEVICE_NEXT_SCAN.clear();
    }

    /** Drops the entity's runtime so the map does not grow without bound. */
    public static void forget(Entity entity) {
        RUNTIMES.remove(entity.getUUID());
    }

    /**
     * A dying player's devices are switched off on the stack, so a kept or picked-up device does not re-cloak anyone
     * through the relog restore. The cooldown stays on the device.
     */
    public static void onDeath(ServerPlayer player) {
        var runtime = RUNTIMES.get(player.getUUID());

        if (runtime != null && runtime.cloaked) {
            setCloaked(player, runtime, false);
        }

        setStoredActivation(player, false);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Sync
    // ---------------------------------------------------------------------------------------------------------------

    /**
     * Registered against {@code onPlayerStartTrackingEntity}. Sends the cloak state to a player who comes into range of
     * a wearer. An uncloaked wearer is sent too: the watcher may have left range while it was cloaked, missed the
     * uncloak, and still hold the old state for the same entity.
     */
    public static void onStartTracking(Entity tracked, Player observer) {
        if (!(observer instanceof ServerPlayer serverObserver) || !(tracked instanceof LivingEntity living)) {
            return;
        }

        // Mud too: vanilla sends no effect data on pairing, so a muddy mob would read as thermally visible until a
        // refresh.
        var mudTicks = PredatorMud.remainingTicks(living);

        if (mudTicks > 0) {
            Predator.MOD.networking()
                .sendToClient(serverObserver, new S2CMudStatePayload(tracked.getId(), mudTicks));
        }

        // A mob without a runtime has never cloaked while loaded, so it sends nothing. Players always send: a player's
        // runtime is dropped once they put the device away, possibly after the watcher missed the uncloak.
        var runtime = RUNTIMES.get(living.getUUID());

        if (runtime == null && !(living instanceof Player)) {
            return;
        }

        Predator.MOD.networking()
            .sendToClient(serverObserver, new S2CCloakStatePayload(tracked.getId(), runtime != null && runtime.cloaked));
    }

    /**
     * Engages the field on a non-player wearer (the yautja). Driven by AI instead of an item; every other rule is
     * shared.
     */
    public static void engage(LivingEntity entity) {
        if (entity.level().isClientSide || entity instanceof ServerPlayer) {
            return;
        }

        var runtime = RUNTIMES.computeIfAbsent(entity.getUUID(), uuid -> new Runtime());

        if (runtime.cloaked) {
            return;
        }

        runtime.absorbedDamage = 0.0F;
        runtime.revealUntilTick = 0;
        runtime.continuousWetTicks = 0;
        setCloakedInternal(entity, runtime, true);
    }

    /**
     * Drops the field for {@code ticks}, after which it returns on its own. Calling again while open extends the
     * window. The plasma caster holds one open while deployed. Costs no overload or cooldown: those are for damage
     * breaking the field, not for choosing to show yourself.
     */
    public static void revealFor(LivingEntity entity, int ticks) {
        if (entity.level().isClientSide) {
            return;
        }

        if (!(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        var runtime = RUNTIMES.get(entity.getUUID());

        if (runtime == null) {
            return;
        }

        var until = serverLevel.getServer().getTickCount() + ticks;

        if (until > runtime.revealUntilTick) {
            runtime.revealUntilTick = until;
        }

        if (!runtime.cloaked) {
            return;
        }

        if (entity instanceof ServerPlayer serverPlayer) {
            setCloaked(serverPlayer, runtime, false);
            return;
        }

        setCloakedInternal(entity, runtime, false);
    }

    /**
     * {@return whether a deliberate reveal window is still open on this wearer} {@code YautjaCloakGoal} checks this so
     * it does not re-cloak a yautja during its melee-hit reveal.
     */
    public static boolean isRevealed(LivingEntity entity) {
        var runtime = RUNTIMES.get(entity.getUUID());

        if (runtime == null || !(entity.level() instanceof ServerLevel serverLevel)) {
            return false;
        }

        return serverLevel.getServer().getTickCount() < runtime.revealUntilTick;
    }

    /** {@return whether this wearer is still inside an overload cooldown} */
    public static boolean isOnCooldown(LivingEntity entity) {
        var runtime = RUNTIMES.get(entity.getUUID());

        if (runtime == null || !(entity.level() instanceof ServerLevel serverLevel)) {
            return false;
        }

        return serverLevel.getServer().getTickCount() < runtime.cooldownUntilTick;
    }

    /**
     * Per-tick rule for a cloaked non-player wearer: water tolerance. Driven from {@code YautjaCloakGoal}, so only mobs
     * that have a cloak pay for it; that goal also re-cloaks after a melee reveal (through {@link #isRevealed}).
     */
    public static void tickNonPlayer(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        var runtime = RUNTIMES.get(entity.getUUID());

        if (runtime == null || !runtime.cloaked) {
            return;
        }

        var now = serverLevel.getServer().getTickCount();

        if (entity.isInWaterOrRain()) {
            runtime.wetGraceTicks = PredatorCloak.WATER_GRACE_TICKS;
            runtime.continuousWetTicks++;

            if (runtime.continuousWetTicks >= PredatorCloak.WATER_TOLERANCE_TICKS) {
                setCloakedInternal(entity, runtime, false);
                runtime.continuousWetTicks = 0;
                runtime.absorbedDamage = 0.0F;
                runtime.cooldownUntilTick = now + PredatorCloak.COOLDOWN_TICKS;
            }
        } else if (runtime.wetGraceTicks > 0) {
            // Same grace as players, so a yautja hopping a stream cannot dodge the water limit.
            runtime.wetGraceTicks--;
            runtime.continuousWetTicks++;
        } else {
            runtime.continuousWetTicks = 0;
        }
    }

    /**
     * Engagement shared by every wearer: set the flag and tell tracking clients. Player extras live in
     * {@link #setCloaked}, which calls this.
     */
    private static void setCloakedInternal(LivingEntity entity, Runtime runtime, boolean cloaked) {
        if (runtime.cloaked == cloaked && runtime.broadcastState == cloaked) {
            return;
        }

        runtime.cloaked = cloaked;
        runtime.broadcastState = cloaked;

        Predator.MOD.networking()
            .sendToAllClientsTrackingEntity(entity, new S2CCloakStatePayload(entity.getId(), cloaked));

        if (cloaked) {
            PredatorCloakLostTrack.onConcealed(entity);
        }
    }

    private static void setCloaked(ServerPlayer player, Runtime runtime, boolean cloaked) {
        if (runtime.cloaked == cloaked && runtime.broadcastState == cloaked) {
            return;
        }

        runtime.cloaked = cloaked;
        runtime.broadcastState = cloaked;

        // Stored on the device, so it survives a relog and travels with the item; the inventory sweep re-engages from
        // it.
        setStoredActivation(player, cloaked);

        // HUD marker only, so a cloaked player can tell in first person.
        if (cloaked) {
            player.addEffect(new MobEffectInstance(PredatorMobEffects.getCloakHolder(), -1, 0, true, false, true));
        } else {
            player.removeEffect(PredatorMobEffects.getCloakHolder());
        }

        if (cloaked) {
            PredatorCloakLostTrack.onConcealed(player);
        }

        var payload = new S2CCloakStatePayload(player.getId(), cloaked);
        // Includes the wearer (BLib sends to trackers and self).
        Predator.MOD.networking().sendToAllClientsTrackingEntity(player, payload);
    }

    private static void startCooldown(ServerPlayer player, Runtime runtime, int now) {
        runtime.absorbedDamage = 0.0F;
        runtime.continuousWetTicks = 0;
        runtime.revealUntilTick = 0;
        runtime.cooldownUntilTick = now + PredatorCloak.COOLDOWN_TICKS;
        runtime.lastOverloadMessageTick = 0;
        setStoredCooldown(player, player.level().getGameTime() + PredatorCloak.COOLDOWN_TICKS);

        // Vanilla's cooldown tracker is already synced and draws the sweep overlay on the icon for free.
        player.getCooldowns().addCooldown(PredatorItems.CLOAKING_DEVICE.get(), PredatorCloak.COOLDOWN_TICKS);
        player.level()
            .playSound(null, player.blockPosition(), PredatorSoundEvents.CLOAK_OFF.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
    }

    private static boolean hasDevice(Player player) {
        var inventory = player.getInventory();

        for (var index = 0; index < inventory.getContainerSize(); index++) {
            if (isDevice(inventory.getItem(index))) {
                return true;
            }
        }

        return isDevice(player.getOffhandItem()) || isDevice(seatedDevice(player));
    }

    /**
     * The device seated in the worn gauntlet. It lives in the gauntlet's contents component, not an inventory slot, so
     * every read and write here covers it too.
     */
    private static ItemStack seatedDevice(Player player) {
        var gauntlet = GauntletItem.equipped(player);

        return gauntlet.isEmpty() ? ItemStack.EMPTY : new GauntletContents(gauntlet).getItem(GauntletContents.CLOAK_SLOT);
    }

    /**
     * Writes a component onto the seated device. The contents hand out copies, so the write goes back through setItem.
     */
    private static <V> void setOnSeatedDevice(Player player, net.minecraft.core.component.DataComponentType<V> type, V value) {
        var gauntlet = GauntletItem.equipped(player);

        if (gauntlet.isEmpty()) {
            return;
        }

        var contents = new GauntletContents(gauntlet);
        var seated = contents.getItem(GauntletContents.CLOAK_SLOT);

        if (isDevice(seated)) {
            seated.set(type, value);
            contents.setItem(GauntletContents.CLOAK_SLOT, seated);
        }
    }

    /**
     * Reads the stored on/off flag from whichever cloaking device the player carries. Stored on the stack so it
     * survives a relog on both loaders.
     */
    private static boolean storedActivation(Player player) {
        var inventory = player.getInventory();

        for (var index = 0; index < inventory.getContainerSize(); index++) {
            var stack = inventory.getItem(index);

            if (isDevice(stack) && Boolean.TRUE.equals(stack.get(PredatorDataComponents.CLOAK_ACTIVE.get()))) {
                return true;
            }
        }

        var seated = seatedDevice(player);

        return isDevice(seated) && Boolean.TRUE.equals(seated.get(PredatorDataComponents.CLOAK_ACTIVE.get()));
    }

    /** {@return ticks left on a cooldown recorded before the last relog, or 0 if none} */
    private static int storedCooldownRemaining(Player player) {
        var inventory = player.getInventory();
        var now = player.level().getGameTime();

        for (var index = 0; index < inventory.getContainerSize(); index++) {
            var stack = inventory.getItem(index);

            if (!isDevice(stack)) {
                continue;
            }

            var until = stack.get(PredatorDataComponents.CLOAK_COOLDOWN_UNTIL.get());

            if (until != null && until > now) {
                return (int) Math.min(until - now, PredatorCloak.COOLDOWN_TICKS);
            }
        }

        var seated = seatedDevice(player);

        if (isDevice(seated)) {
            var until = seated.get(PredatorDataComponents.CLOAK_COOLDOWN_UNTIL.get());

            if (until != null && until > now) {
                return (int) Math.min(until - now, PredatorCloak.COOLDOWN_TICKS);
            }
        }

        return 0;
    }

    private static void setStoredCooldown(Player player, long untilGameTime) {
        var inventory = player.getInventory();

        for (var index = 0; index < inventory.getContainerSize(); index++) {
            var stack = inventory.getItem(index);

            if (isDevice(stack)) {
                stack.set(PredatorDataComponents.CLOAK_COOLDOWN_UNTIL.get(), untilGameTime);
            }
        }

        setOnSeatedDevice(player, PredatorDataComponents.CLOAK_COOLDOWN_UNTIL.get(), untilGameTime);
    }

    private static void setStoredActivation(Player player, boolean active) {
        var inventory = player.getInventory();

        for (var index = 0; index < inventory.getContainerSize(); index++) {
            var stack = inventory.getItem(index);

            if (isDevice(stack)) {
                stack.set(PredatorDataComponents.CLOAK_ACTIVE.get(), active);
            }
        }

        setOnSeatedDevice(player, PredatorDataComponents.CLOAK_ACTIVE.get(), active);
    }

    private static boolean isDevice(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof CloakingDeviceItem;
    }

    private static void message(ServerPlayer player, Component component) {
        player.displayClientMessage(component, true);
    }
}
