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
 * Nov 18 - the SHOULDER CASTER: a hand caster loaded into the worn gauntlet, fired from a mount on the player's back.
 * <h2>His spec</h2>
 * <ul>
 * <li>[stated] "It goes in one of the gauntlet ammo slots and is selected shift right clicking like the other
 * ammos."</li>
 * <li>[stated] "Its bolt damage etc is all the same" - the hand caster's own bolt, charge, enchantments and shots
 * ({@link HandCasterItem#fireBolt}).</li>
 * <li>[stated] hold right-click to charge, let go to fire - "what if you dont want to fire or attack it would be
 * constantly making the charge effect and sound" - so nothing charges unless the button is held.</li>
 * <li>[stated] it locks onto the nearest target automatically, middle mouse changes target; 32 blocks; hostile mobs and
 * players, never your own tamed animals; about a second to lock; before the lock a shot goes where you look.</li>
 * <li>[stated] the lasers and the three dots still show while cloaked.</li>
 * <li>[stated] Nov 18, design change: "the aiming with the lasers and auto aiming is only if the player is wearing the
 * pred helmet. If they aren't then it shoots where they are looking when they release the button no aiming." No helmet:
 * no target, no lock, no lasers or reticle - the bolt goes where the player is looking at the moment of release
 * ({@link #hasTargeting}). Nov 20, [stated] "yeah have it move then with the mask we can do the eventual auto
 * targeting": the caster still turns to follow the look, so the barrel points where the bolt will go.</li>
 * <li>[stated] Nov 21, two hotkeys. The targeting MODE, mask only - "autofire locks on and auto charges and shoot /
 * auto target just the auto targeting player hits right click to shoot and off" ({@link #toggleTargeting},
 * CasterTargetingMode); off means no target, lock or lasers, the caster still up, following the look and firing where
 * the player looks. STAND DOWN "turns off the castor basically ... puts it in like passive mode so it doesnt target and
 * autocorrect": it folds down while still selected - no target, no aiming, no charge - until stand down is pressed
 * again or the caster is selected again ({@link #standDown}).</li>
 * <li>[stated] Nov 21: "autolock on should target monsters and potential threats like marines or creatures that can
 * attack you back" - never cows or villagers, with a data-pack blacklist - and "Auto fire will lockon charge and fire
 * automatically onto enemies actively attacking you so like for example ghasts. This way you dont start fights with
 * marines accidentally". Who is attacking is known only here, so it is sent to the shooter ({@link #threats}); the
 * client's lock puts attackers first and auto fire shoots nothing else.</li>
 * </ul>
 * <h2>Who decides what</h2> Everything that changes the world is decided HERE, on the server: the charge, the reload,
 * the bolt, the shot spent. The client picks the target (it is what the player sees and can see) and reports it; the
 * server checks it is real, near and alive before aiming at it, and tells everyone tracking the shooter, so every
 * player sees the same lasers on the same target.
 */
public final class ShoulderCaster {

    /** [stated] "Range: 32 blocks." */
    public static final double TARGET_RANGE = 32.0D;

    /** [stated] about a second for the triangle to close. */
    public static final int LOCK_TICKS = 20;

    /** A reported target further than this is refused - the range plus room for both to move between packets. */
    private static final double MAX_REPORTED_DISTANCE = TARGET_RANGE + 8.0D;

    /**
     * Where the barrel's tip sits on the back, in Blockbench pixels, with the caster deployed and pointing ahead (read
     * off his model at {@code caster.ready}). The server's muzzle - for the bolt and the sparks other players see.
     */
    private static final double MUZZLE_X = -6.206D;

    private static final double MUZZLE_Y = 26.904D;

    private static final double MUZZLE_Z = -3.902D;

    /** How far the model drops when crouching, near enough. */
    private static final double CROUCH_DROP = 0.2D;

    /**
     * Set by the client when it starts: told when the worn gauntlet's right-click reaches the shoulder caster, which
     * only happens once the main hand has passed on the click (vanilla tries the main hand first). The client arms its
     * trigger from that. A plain hook so this class never names a client class.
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
     * Nov 21 - whether each player's caster was up at the last worn-gauntlet tick, that tick, and the player's entity
     * id then (see {@link #servo}). A new id means a new login - the old entry belongs to the last session.
     */
    private record Mount(
        boolean up,
        boolean targeting,
        long tick,
        int entityId
    ) {}

    private static final Map<UUID, Mount> MOUNTS = new HashMap<>();

    /** Nov 21 - [stated] the servo sounds "need to be lower volume" in game. */
    private static final float SERVO_VOLUME = 0.35F;

    /** Nov 21 - the targeting initiate, heard around the player like the servo but a little louder. */
    private static final float INITIATE_VOLUME = 0.6F;

    /**
     * Nov 21 - the attackers last sent to each shooter (see {@link #threats}), so a list goes out only when it changes.
     */
    private static final Map<UUID, List<Integer>> THREATS = new HashMap<>();

    /** Nov 21 - how often the attackers are looked for, in ticks: a quarter second, quick enough for auto fire. */
    private static final int THREAT_SCAN_TICKS = 5;

    /**
     * Nov 21 - how long a hit counts as an attack, in ticks (5 seconds): vanilla's own window for who last hurt whom,
     * the one {@link LivingEntity#getLastHurtByMob} uses.
     */
    private static final int RECENT_HIT_TICKS = 100;

    private ShoulderCaster() {
        throw new UnsupportedOperationException();
    }

    /**
     * {@return whether the player has the shoulder caster's targeting} [stated] only while wearing the predator helmet
     * (the same check as the vision's, the jungle predator helmet in the head slot), and Nov 21 only while the worn
     * gauntlet's targeting mode is not OFF.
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
     * {@return this gauntlet's targeting mode (Nov 21) - auto target when none is stored}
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
     * {@return whether the caster is stood down on this gauntlet (Nov 21)}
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
     * The muzzle for a given position and body turn - so the client can use the frame's interpolated values.
     *
     * @param player   the player (crouching lowers it)
     * @param position where the player stands
     * @param bodyYaw  the body's turn, degrees
     * @return the point in the world
     */
    public static Vec3 muzzle(Player player, Vec3 position, float bodyYaw) {
        // The model turns by 180 - yaw about +Y, Blockbench pixels to blocks - the renderer's own mapping.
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

        // ⚠ The main hand's own right-click wins - the same rule as every other gauntlet shot.
        if (slot < 0 || player.getMainHandItem().is(PredatorItemTags.BLOCKS_GAUNTLET_FIRE) || !player.isAlive()) {
            return;
        }

        var contents = new GauntletContents(gauntlet);
        var caster = contents.getItem(slot);

        if (!(caster.getItem() instanceof HandCasterItem) || player.getCooldowns().isOnCooldown(caster.getItem())) {
            return;
        }

        if (HandCasterItem.shots(caster) <= 0) {
            // [stated] the hand caster's rule: it reloads only when empty, from a plasma core in the inventory.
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
     * The button came up: fire, as hard as it was charged - at the locked target, or where the player is looking.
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

        // ⚠ Only the caster that was charged, still selected and still in the slot it was charged in.
        if (slot != charge.slot()) {
            return;
        }

        var contents = new GauntletContents(gauntlet);
        var caster = contents.getItem(slot);

        if (!(caster.getItem() instanceof HandCasterItem)) {
            return;
        }

        var held = level.getGameTime() - charge.startTick();

        if (held < HandCasterItem.MIN_CHARGE_TICKS) {
            return;
        }

        var muzzle = muzzle(player);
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

        // ⚠ No helmet, no target - a report from a client that still thinks it has one is refused.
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

        // ⚠ Taking the helmet off between the lock and the shot drops the lock: the bolt goes where the player looks.
        if (target == null || !target.locked() || !hasTargeting(player)) {
            return null;
        }

        var entity = player.level().getEntity(target.entityId());

        return entity instanceof LivingEntity living && living.isAlive()
            && living.distanceToSqr(player) <= MAX_REPORTED_DISTANCE * MAX_REPORTED_DISTANCE ? living : null;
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

        // Nov 21 (check pass) - a new login: the entity id changed since this player was last seen. Nothing calls
        // forget() when a player leaves, so a charge held at logout was still here - its sparks sent and the hold loop
        // playing for everyone around them, for ever - and a stale attacker list kept the new session from being told
        // who is attacking. Anything left from the last session goes. (Respawning keeps the id, and its own death has
        // already cancelled the charge.)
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
     * The selection moved on or off the shoulder caster: any charge and target are dropped. Nov 21 - the servo sounds
     * moved to {@link #servo}, which also hears the gauntlet being put on with the caster already selected; and
     * selecting the caster raises it if it had been stood down.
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
     * Nov 21 - [stated] "when you equip and select the castor in the gauntlet it makes the rise noise and makes the
     * lower when you change selection". Called every tick the gauntlet is worn, so it hears every way the caster comes
     * up: selected in the gauntlet, or the gauntlet put on with the caster already selected (a gap in these ticks means
     * the gauntlet was off, so the caster was down). It goes down - the lower sound - when the selection moves off it
     * or it is taken out while the gauntlet stays on. Taking the gauntlet off is silent; so is the first tick a player
     * is seen (logging in), so nobody hears a swing that did not happen.
     *
     * @param up whether the caster is up this tick (selected and loaded)
     */
    private static void servo(ServerLevel level, Player player, boolean up) {
        var now = level.getGameTime();
        var targeting = up && hasTargeting(player);
        var last = MOUNTS.put(player.getUUID(), new Mount(up, targeting, now, player.getId()));

        // First tick seen, or the first of a new login (a fresh entity id; respawning keeps the id): nothing swung.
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

        // [stated] the initiate "plays when you have the pred mask on and you select the castor", with the rise - and
        // whenever targeting comes on with the caster already up (mask put on, auto-targeting switched back on).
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
     * Nov 21 - the targeting hotkey: steps the worn gauntlet's targeting mode on - auto fire, auto target, off, round
     * again (CasterTargetingMode). Off, the caster keeps working as it does without the mask - up, following the look,
     * firing where the player looks - with no target, lock or lasers. Auto fire's own charging and firing is driven by
     * the shooter's client through the ordinary trigger (ShoulderCasterClient), so the server checks it like any shot.
     * Needs a caster loaded in the worn gauntlet and the mask on: the modes are the mask's targeting system.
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
     * Nov 21 - the stand down hotkey: folds the selected caster down into passive mode, or raises it again. Down, it
     * does not target, aim or charge; the lower servo plays as it folds and the rise (and initiate, with the mask) as
     * it comes back up - {@link #servo} hears both. Needs the caster selected in the worn gauntlet.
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
     * Nov 21 - [stated] "Auto fire will lockon charge and fire automatically onto enemies actively attacking you" and
     * auto lock "wont target a cow over an attacking enemy". Who is attacking the player is only known here - a mob's
     * target is never sent to clients - so every {@link #THREAT_SCAN_TICKS} ticks, while the caster is up and
     * targeting, the shooter is told which living things within reach are attacking them: a mob whose target is the
     * player, a neutral mob angry at them, the last thing that hurt them, and anything (a player too) that hit them in
     * the last {@link #RECENT_HIT_TICKS} ticks. Sent only when the list changes; an empty one when the targeting stops.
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

        // The last thing that hurt the player - vanilla forgets it after 5 seconds. A projectile counts for its
        // shooter,
        // so a ghast's fireball names the ghast.
        if (player.getLastHurtByMob() == entity) {
            return true;
        }

        // Anything that hit the player lately, even if something else has hurt them since - a second attacker, a
        // player.
        return entity.getLastHurtMob() == player && entity.tickCount - entity.getLastHurtMobTimestamp() < RECENT_HIT_TICKS;
    }

    /**
     * Forgets a player - logged out, or changed dimension.
     *
     * @param player the player
     */
    public static void forget(Player player) {
        CHARGING.remove(player.getUUID());
        TARGETS.remove(player.getUUID());
        MOUNTS.remove(player.getUUID());
        THREATS.remove(player.getUUID());
    }

    /** Tells everyone tracking the shooter - the shooter included - its charge and target. */
    private static void broadcast(Player player) {
        if (player.level().isClientSide) {
            return;
        }

        var charge = CHARGING.get(player.getUUID());
        var target = TARGETS.get(player.getUUID());
        var chargeTicks = HandCasterItem.CHARGE_TICKS;

        if (charge != null) {
            var caster = new GauntletContents(GauntletItem.equipped(player)).getItem(charge.slot());
            chargeTicks = HandCasterItem.chargeTicks(caster, player);
        }

        Predator.MOD.networking()
            .sendToAllClientsTrackingEntity(
                player,
                new S2CShoulderCasterPayload(
                    player.getId(),
                    charge != null,
                    chargeTicks,
                    target != null ? target.entityId() : -1,
                    target != null && target.locked()
                )
            );
    }
}
