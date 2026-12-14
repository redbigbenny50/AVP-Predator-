package com.predator.common.gameplay.item.gauntlet;

import com.predator.Predator;
import com.predator.common.gameplay.item.GauntletItem;
import com.predator.common.gameplay.item.HandCasterItem;
import com.predator.common.gameplay.menu.GauntletContents;
import com.predator.common.network.packet.S2CShoulderCasterPayload;
import com.predator.common.network.packet.S2CShoulderCasterThreatsPayload;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorArmorItems;
import com.predator.common.registry.tag.PredatorItemTags;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The shoulder caster: a hand caster loaded into the worn gauntlet, selected like other gauntlet ammo and fired from a
 * mount on the back with the hand caster's own bolt ({@link HandCasterItem#fireBolt}); hold to charge, release to fire.
 * With the predator mask it auto-targets threats within 32 blocks (modes: auto fire, auto target, off); without it the
 * bolt goes where the player looks. Stand down folds it into passive mode. The server decides everything that changes
 * the world; the client picks and reports the target, which the server checks and relays to everyone tracking.
 */
public final class ShoulderCaster {

    /** Targeting range, blocks. */
    public static final double TARGET_RANGE = 32.0D;

    /** About a second for the lock triangle to close. */
    public static final int LOCK_TICKS = 20;

    /** A reported target further than this is refused: the range plus room for both to move between packets. */
    private static final double MAX_REPORTED_DISTANCE = TARGET_RANGE + 8.0D;

    /**
     * Where the barrel's tip sits on the back, in Blockbench pixels, deployed and pointing ahead (from the model at
     * {@code caster.ready}). The server's muzzle, for the bolt and the sparks other players see.
     */
    private static final double MUZZLE_X = -6.206D;

    private static final double MUZZLE_Y = 26.904D;

    private static final double MUZZLE_Z = -3.902D;

    /** How far the model drops when crouching, near enough. */
    private static final double CROUCH_DROP = 0.2D;

    /**
     * Set by the client: called when the worn gauntlet's right-click reaches the shoulder caster (after the main hand
     * has passed on it), so the client can arm its trigger. A plain hook so this class never names a client class.
     */
    public static volatile Consumer<Player> clientUse = player -> {};

    private record Charge(
        long startTick,
        int slot
    ) {}

    private record Target(
        int entityId,
        boolean locked
    ) {}

    private static final Map<UUID, Charge> CHARGING = new HashMap<>();

    private static final Map<UUID, Target> TARGETS = new HashMap<>();

    /**
     * Whether each player's caster was up at the last worn-gauntlet tick, that tick, and the entity id then (see
     * {@link #servo}). A new id means a new login.
     */
    private record Mount(
        boolean up,
        boolean targeting,
        long tick,
        int entityId
    ) {}

    private static final Map<UUID, Mount> MOUNTS = new HashMap<>();

    /** Servo sounds are kept quiet. */
    private static final float SERVO_VOLUME = 0.35F;

    /** The targeting initiate, heard around the player like the servo but a little louder. */
    private static final float INITIATE_VOLUME = 0.6F;

    /** The attackers last sent to each shooter (see {@link #threats}), so a list goes out only when it changes. */
    private static final Map<UUID, List<Integer>> THREATS = new HashMap<>();

    /** How often the attackers are looked for, in ticks: a quarter second, quick enough for auto fire. */
    private static final int THREAT_SCAN_TICKS = 5;

    /** How long a hit counts as an attack, in ticks (5 s), matching {@link LivingEntity#getLastHurtByMob}'s window. */
    private static final int RECENT_HIT_TICKS = 100;

    private ShoulderCaster() {
        throw new UnsupportedOperationException();
    }

    /**
     * {@return whether the player has the shoulder caster's targeting}: wearing the predator helmet and the worn
     * gauntlet's targeting mode not OFF.
     *
     * @param player the player
     */
    public static boolean hasTargeting(Player player) {
        return wearsMask(player) && mode(GauntletItem.equipped(player)) != CasterTargetingMode.OFF;
    }

    /**
     * {@return whether the player wears the predator helmet - the mask the targeting needs}
     *
     * @param player the player
     */
    public static boolean wearsMask(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(PredatorArmorItems.JUNGLE_PREDATOR_HELMET.get());
    }

    /**
     * {@return this gauntlet's targeting mode; auto target when none is stored}
     *
     * @param gauntlet the worn gauntlet, or empty
     */
    public static CasterTargetingMode mode(ItemStack gauntlet) {
        if (gauntlet.isEmpty()) {
            return CasterTargetingMode.DEFAULT;
        }

        var name = gauntlet.get(PredatorDataComponents.CASTER_TARGETING_MODE.get());
        return name == null ? CasterTargetingMode.DEFAULT : CasterTargetingMode.byName(name);
    }

    /**
     * {@return whether the caster is stood down on this gauntlet}
     *
     * @param gauntlet the worn gauntlet, or empty
     */
    public static boolean isStoodDown(ItemStack gauntlet) {
        return !gauntlet.isEmpty() && gauntlet.getOrDefault(PredatorDataComponents.CASTER_STOOD_DOWN.get(), false);
    }

    /**
     * {@return the strip slot holding the caster, if the shoulder caster is up: selected, loaded and not stood down;
     * otherwise -1}
     *
     * @param gauntlet the worn gauntlet
     */
    public static int activeSlot(ItemStack gauntlet) {
        if (gauntlet.isEmpty() || GauntletItem.selected(gauntlet) != GauntletAmmo.PLASMA_CASTER || isStoodDown(gauntlet)) {
            return -1;
        }

        return new GauntletContents(gauntlet).firstSlotOf(GauntletAmmo.PLASMA_CASTER);
    }

    /**
     * {@return whether a caster is loaded in this gauntlet at all - what puts the mount on the back}
     *
     * @param gauntlet the worn gauntlet
     */
    public static boolean isLoaded(ItemStack gauntlet) {
        return !gauntlet.isEmpty() && new GauntletContents(gauntlet).firstSlotOf(GauntletAmmo.PLASMA_CASTER) >= 0;
    }

    /**
     * {@return the loaded caster, a copy, or empty}
     *
     * @param gauntlet the worn gauntlet
     */
    public static ItemStack loadedCaster(ItemStack gauntlet) {
        var slot = gauntlet.isEmpty() ? -1 : new GauntletContents(gauntlet).firstSlotOf(GauntletAmmo.PLASMA_CASTER);
        return slot < 0 ? ItemStack.EMPTY : new GauntletContents(gauntlet).getItem(slot);
    }

    /**
     * The muzzle on a player's back, the caster deployed and facing where the body faces.
     *
     * @param player the player
     * @return the point in the world
     */
    public static Vec3 muzzle(Player player) {
        return muzzle(player, player.position(), player.yBodyRot);
    }

    /**
     * The muzzle for a given position and body turn, so the client can use the frame's interpolated values.
     *
     * @param player   the player (crouching lowers it)
     * @param position where the player stands
     * @param bodyYaw  the body's turn, degrees
     * @return the point in the world
     */
    public static Vec3 muzzle(Player player, Vec3 position, float bodyYaw) {
        // The model turns by 180 - yaw about +Y, Blockbench pixels to blocks: the renderer's own mapping.
        var angle = Math.toRadians(180.0F - bodyYaw);
        var cos = Math.cos(angle);
        var sin = Math.sin(angle);
        var x = MUZZLE_X / 16.0D;
        var z = MUZZLE_Z / 16.0D;
        var drop = player.isCrouching() ? CROUCH_DROP : 0.0D;

        return position.add(x * cos + z * sin, MUZZLE_Y / 16.0D - drop, -x * sin + z * cos);
    }

    // ---------------------------------------------------------------- what the client reports

    /**
     * The button went down with the shoulder caster selected: charge, or reload an empty caster.
     *
     * @param player the player
     */
    public static void press(Player player) {
        var gauntlet = GauntletItem.equipped(player);
        var slot = activeSlot(gauntlet);

        // The main hand's own right-click wins, as for every other gauntlet shot.
        if (slot < 0 || player.getMainHandItem().is(PredatorItemTags.BLOCKS_GAUNTLET_FIRE) || !player.isAlive()) {
            return;
        }

        var contents = new GauntletContents(gauntlet);
        var caster = contents.getItem(slot);

        if (!(caster.getItem() instanceof HandCasterItem) || player.getCooldowns().isOnCooldown(caster.getItem())) {
            return;
        }

        if (HandCasterItem.shots(caster) <= 0) {
            // The hand caster's rule: it reloads only when empty, from a plasma core in the inventory.
            if (HandCasterItem.reload(player, caster)) {
                contents.setItem(slot, caster);
            }

            return;
        }

        CHARGING.put(player.getUUID(), new Charge(player.level().getGameTime(), slot));
        player.level()
            .playSound(null, player.blockPosition(), PredatorSoundEvents.HAND_CASTER_CHARGE.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
        broadcast(player);
    }

    /**
     * The button came up: fire, as hard as it was charged, at the locked target or where the player is looking.
     *
     * @param player the player
     */
    public static void release(Player player) {
        var charge = CHARGING.remove(player.getUUID());
        broadcast(player);

        if (charge == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }

        var gauntlet = GauntletItem.equipped(player);
        var slot = activeSlot(gauntlet);

        // Only the caster that was charged, still selected and still in the slot it was charged in.
        if (slot != charge.slot()) {
            return;
        }

        var contents = new GauntletContents(gauntlet);
        var caster = contents.getItem(slot);

        // Re-checked as press() checks them: a caster swapped into the slot mid-charge must still have a shot and be
        // off cooldown, or an empty one would fire anyway.
        if (
            !(caster.getItem() instanceof HandCasterItem) || !player.isAlive() || HandCasterItem.shots(caster) <= 0
                || player.getCooldowns().isOnCooldown(caster.getItem())
        ) {
            return;
        }

        var held = level.getGameTime() - charge.startTick();

        if (held < HandCasterItem.MIN_CHARGE_TICKS) {
            return;
        }

        var muzzle = HandCasterItem.unobstructedMuzzle(level, player, muzzle(player));
        var target = lockedTarget(player);
        var aim = target != null ? target.getBoundingBox().getCenter() : HandCasterItem.aimPoint(player);
        var power = Math.min(1.0F, (float) held / HandCasterItem.chargeTicks(caster, player));

        HandCasterItem.fireBolt(level, player, caster, power, muzzle, aim);
        contents.setItem(slot, caster);
    }

    /**
     * Let go, switched away, opened a screen: the charge is dropped, nothing fired or spent.
     *
     * @param player the player
     */
    public static void cancel(Player player) {
        if (CHARGING.remove(player.getUUID()) != null) {
            broadcast(player);
        }
    }

    /**
     * The client's target: an entity id (or -1) and whether its lock has closed. Checked, kept and passed on.
     *
     * @param player   the player
     * @param entityId the target, or -1
     * @param locked   whether the lock has closed
     */
    public static void target(Player player, int entityId, boolean locked) {
        Target target = null;

        // No helmet, no target: a report from a client that still thinks it has one is refused.
        if (entityId >= 0 && hasTargeting(player) && activeSlot(GauntletItem.equipped(player)) >= 0) {
            var entity = player.level().getEntity(entityId);

            if (
                entity instanceof LivingEntity living && living != player && living.isAlive()
                    && living.distanceToSqr(player) <= MAX_REPORTED_DISTANCE * MAX_REPORTED_DISTANCE
            ) {
                target = new Target(entityId, locked);
            }
        }

        var before = TARGETS.get(player.getUUID());

        if (target == null) {
            TARGETS.remove(player.getUUID());
        } else {
            TARGETS.put(player.getUUID(), target);
        }

        if (!java.util.Objects.equals(before, target)) {
            broadcast(player);
        }
    }

    private static @Nullable LivingEntity lockedTarget(Player player) {
        var target = TARGETS.get(player.getUUID());

        // Taking the helmet off between the lock and the shot drops the lock: the bolt goes where the player looks.
        if (target == null || !target.locked() || !hasTargeting(player)) {
            return null;
        }

        var entity = player.level().getEntity(target.entityId());

        // The target comes from the client, so the server checks the sight line itself, once per shot: a lock held
        // on a mob that walked behind a wall (or one a modified client reported) sends the bolt where the player looks,
        // not into the wall in front of the mob.
        return entity instanceof LivingEntity living && living.isAlive()
            && living.distanceToSqr(player) <= MAX_REPORTED_DISTANCE * MAX_REPORTED_DISTANCE
            && player.hasLineOfSight(living) ? living : null;
    }

    /**
     * Every tick a gauntlet is worn: drops a charge whose caster is gone or deselected, sends the charge sparks to the
     * players watching, and clears a target that has died or left.
     *
     * @param player   the wearer
     * @param gauntlet the worn gauntlet
     */
    public static void tick(Player player, ItemStack gauntlet) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        // A new login (the entity id changed): drop anything left from the last session, or a charge held at logout
        // keeps its sparks and hold loop going. Respawning keeps the id, and death already cancelled the charge.
        var mount = MOUNTS.get(player.getUUID());

        if (mount != null && mount.entityId() != player.getId()) {
            CHARGING.remove(player.getUUID());
            TARGETS.remove(player.getUUID());
            THREATS.remove(player.getUUID());
        }

        var slot = activeSlot(gauntlet);
        servo(level, player, slot >= 0);
        threats(level, player, slot >= 0 && hasTargeting(player));
        var charge = CHARGING.get(player.getUUID());

        if (charge != null) {
            if (slot != charge.slot() || !player.isAlive()) {
                cancel(player);
            } else {
                var caster = new GauntletContents(gauntlet).getItem(slot);
                var progress = Math.min(
                    1.0F,
                    (float) (level.getGameTime() - charge.startTick()) / HandCasterItem.chargeTicks(caster, player)
                );
                HandCasterItem.sendChargeSparksToOthers(level, player, muzzle(player), progress);
            }
        }

        var target = TARGETS.get(player.getUUID());

        if (
            target != null
                && (slot < 0 || !hasTargeting(player) || !(level.getEntity(target.entityId()) instanceof LivingEntity living) || !living
                    .isAlive())
        ) {
            TARGETS.remove(player.getUUID());
            broadcast(player);
        }
    }

    /**
     * The selection moved on or off the shoulder caster: any charge and target are dropped, and selecting the caster
     * raises it if it had been stood down. The servo sounds are played by {@code servo}.
     *
     * @param player   the player
     * @param gauntlet the gauntlet whose selection changed
     * @param from     the old selection
     * @param to       the new selection
     */
    public static void onSelectionChanged(Player player, ItemStack gauntlet, GauntletAmmo from, GauntletAmmo to) {
        var before = from == GauntletAmmo.PLASMA_CASTER;
        var after = to == GauntletAmmo.PLASMA_CASTER;

        if (before == after) {
            return;
        }

        if (after) {
            gauntlet.remove(PredatorDataComponents.CASTER_STOOD_DOWN.get());
        }

        if (!after) {
            cancel(player);
            TARGETS.remove(player.getUUID());
            broadcast(player);
        }
    }

    /**
     * Plays the rise and lower servo sounds. Called every tick the gauntlet is worn, so it hears every way the caster
     * comes up, including putting the gauntlet on with it selected (a gap in ticks means it was off). Taking the
     * gauntlet off and the first tick a player is seen are silent.
     *
     * @param up whether the caster is up this tick (selected and loaded)
     */
    private static void servo(ServerLevel level, Player player, boolean up) {
        var now = level.getGameTime();
        var targeting = up && hasTargeting(player);
        var last = MOUNTS.put(player.getUUID(), new Mount(up, targeting, now, player.getId()));

        // First tick seen, or a new login (fresh entity id; respawning keeps it): nothing swung.
        if (last == null || last.entityId() != player.getId()) {
            return;
        }

        var contiguous = now - last.tick() <= 1L;
        var wasUp = last.up() && contiguous;
        var wasTargeting = last.targeting() && contiguous;

        if (up != wasUp && (up || contiguous)) {
            level.playSound(
                null,
                player.blockPosition(),
                up ? PredatorSoundEvents.SHOULDER_CASTER_EQUIP.get() : PredatorSoundEvents.SHOULDER_CASTER_STOW.get(),
                SoundSource.PLAYERS,
                SERVO_VOLUME,
                1.0F
            );
        }

        // The targeting initiate plays with the rise when the mask is on, and whenever targeting comes on with the
        // caster already up (mask put on, auto targeting switched back on).
        if (targeting && !wasTargeting) {
            level.playSound(
                null,
                player.blockPosition(),
                PredatorSoundEvents.SHOULDER_CASTER_INITIATE.get(),
                SoundSource.PLAYERS,
                INITIATE_VOLUME,
                1.0F
            );
        }
    }

    /**
     * The targeting hotkey: steps the targeting mode through auto fire, auto target and off. Off, the caster works as
     * it does without the mask. Auto fire is driven by the shooter's client through the ordinary trigger, so the server
     * checks it like any shot. Needs a caster loaded and the mask on.
     *
     * @param player the player
     */
    public static void toggleTargeting(Player player) {
        var gauntlet = GauntletItem.equipped(player);

        if (!isLoaded(gauntlet) || !wearsMask(player)) {
            return;
        }

        var next = mode(gauntlet).next();
        gauntlet.set(PredatorDataComponents.CASTER_TARGETING_MODE.get(), next.serializedName());

        if (next == CasterTargetingMode.OFF) {
            cancel(player);

            if (TARGETS.remove(player.getUUID()) != null) {
                broadcast(player);
            }
        }

        player.displayClientMessage(Component.translatable("gauntlet.avp_predator.caster.mode." + next.serializedName()), true);
    }

    /**
     * The stand down hotkey: folds the selected caster into passive mode (no target, aim or charge), or raises it
     * again; {@code servo} plays the sounds. Needs the caster selected in the worn gauntlet.
     *
     * @param player the player
     */
    public static void standDown(Player player) {
        var gauntlet = GauntletItem.equipped(player);

        if (!isLoaded(gauntlet) || GauntletItem.selected(gauntlet) != GauntletAmmo.PLASMA_CASTER) {
            return;
        }

        var down = !isStoodDown(gauntlet);

        if (down) {
            gauntlet.set(PredatorDataComponents.CASTER_STOOD_DOWN.get(), true);
            cancel(player);

            if (TARGETS.remove(player.getUUID()) != null) {
                broadcast(player);
            }
        } else {
            gauntlet.remove(PredatorDataComponents.CASTER_STOOD_DOWN.get());
        }

        player.displayClientMessage(Component.translatable("gauntlet.avp_predator.caster." + (down ? "stand_down" : "raised")), true);
    }

    /**
     * Tells the shooter who is attacking them (only the server knows mob targets), every {@link #THREAT_SCAN_TICKS}
     * ticks while the caster is up and targeting: mobs targeting the player, angry neutral mobs, the last thing that
     * hurt them, and anything that hit them in the last {@link #RECENT_HIT_TICKS} ticks. Auto fire shoots only these.
     * Sent only when the list changes; an empty one when targeting stops.
     *
     * @param active whether the caster is up with its targeting on
     */
    private static void threats(ServerLevel level, Player player, boolean active) {
        if (!(player instanceof ServerPlayer shooter)) {
            return;
        }

        var last = THREATS.get(player.getUUID());

        if (!active) {
            if (last != null) {
                THREATS.remove(player.getUUID());

                if (!last.isEmpty()) {
                    Predator.MOD.networking().sendToClient(shooter, new S2CShoulderCasterThreatsPayload(List.of()));
                }
            }

            return;
        }

        if (last != null && (level.getGameTime() + player.getId()) % THREAT_SCAN_TICKS != 0) {
            return;
        }

        var box = player.getBoundingBox().inflate(MAX_REPORTED_DISTANCE);
        var found = new ArrayList<Integer>();

        for (var living : level.getEntitiesOfClass(LivingEntity.class, box, entity -> isAttacking(player, entity))) {
            found.add(living.getId());
        }

        found.sort(Integer::compare);

        if (!found.equals(last)) {
            THREATS.put(player.getUUID(), found);
            Predator.MOD.networking().sendToClient(shooter, new S2CShoulderCasterThreatsPayload(found));
        }
    }

    /** {@return whether the entity is attacking the player right now} See {@link #threats}. */
    private static boolean isAttacking(Player player, LivingEntity entity) {
        if (entity == player || !entity.isAlive() || entity.distanceToSqr(player) > MAX_REPORTED_DISTANCE * MAX_REPORTED_DISTANCE) {
            return false;
        }

        if (entity instanceof Mob mob && mob.getTarget() == player) {
            return true;
        }

        if (entity instanceof NeutralMob neutral && neutral.isAngryAt(player)) {
            return true;
        }

        // The last thing that hurt the player (vanilla forgets it after 5 s). A projectile counts for its shooter.
        if (player.getLastHurtByMob() == entity) {
            return true;
        }

        // Anything that hit the player lately, even if something else has hurt them since.
        return entity.getLastHurtMob() == player && entity.tickCount - entity.getLastHurtMobTimestamp() < RECENT_HIT_TICKS;
    }

    /**
     * Forgets a player. Called on logout (Predator's entity-remove hook); a new login is also detected by its entity
     * id.
     *
     * @param player the player
     */
    public static void forget(Player player) {
        CHARGING.remove(player.getUUID());
        TARGETS.remove(player.getUUID());
        MOUNTS.remove(player.getUUID());
        THREATS.remove(player.getUUID());
    }

    /** Forgets everyone. Run when the server stops, so charge times don't carry into the next single-player world. */
    public static void clear() {
        CHARGING.clear();
        TARGETS.clear();
        MOUNTS.clear();
        THREATS.clear();
    }

    /**
     * Registered against {@code onPlayerStartTrackingEntity}. Sends a player's charge and target to someone who comes
     * into range, so a watcher who left mid-charge and missed the release does not keep the old charge and laser.
     */
    public static void onStartTracking(net.minecraft.world.entity.Entity tracked, Player observer) {
        if (!(observer instanceof ServerPlayer serverObserver) || !(tracked instanceof Player player)) {
            return;
        }

        Predator.MOD.networking().sendToClient(serverObserver, payloadFor(player));
    }

    /** Tells everyone tracking the shooter, the shooter included, its charge and target. */
    private static void broadcast(Player player) {
        if (player.level().isClientSide) {
            return;
        }

        Predator.MOD.networking().sendToAllClientsTrackingEntity(player, payloadFor(player));
    }

    /** The shooter's current charge and target, as sent to clients. */
    private static S2CShoulderCasterPayload payloadFor(Player player) {
        var charge = CHARGING.get(player.getUUID());
        var target = TARGETS.get(player.getUUID());
        var chargeTicks = HandCasterItem.CHARGE_TICKS;

        if (charge != null) {
            var caster = new GauntletContents(GauntletItem.equipped(player)).getItem(charge.slot());
            chargeTicks = HandCasterItem.chargeTicks(caster, player);
        }

        return new S2CShoulderCasterPayload(
            player.getId(),
            charge != null,
            chargeTicks,
            target != null ? target.entityId() : -1,
            target != null && target.locked()
        );
    }
}
