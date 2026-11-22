package com.predator.client.shouldercaster;

import com.predator.Predator;
import com.predator.client.handcaster.HandCasterClient;
import com.predator.common.gameplay.item.GauntletItem;
import com.predator.common.gameplay.item.HandCasterItem;
import com.predator.common.gameplay.item.gauntlet.CasterTargetingMode;
import com.predator.common.gameplay.item.gauntlet.ShoulderCaster;
import com.predator.common.network.packet.C2SShoulderCasterPayload;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.tag.PredatorEntityTypeTags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Nov 18 - the shoulder caster on the shooter's own client: its target, its lock, its trigger, and middle mouse.
 * <h2>The target</h2> [stated] it "locks onto the nearest target automatically" and "the player can change targets
 * manually" with middle mouse. Within 32 blocks, in sight and in front of the player - never the player's own tamed
 * animals or teammates. Nov 21, [stated] "autolock on should target monsters and potential threats like marines or
 * creatures that can attack you back" (see {@link #isPotentialThreat}) - never passive mobs like cows or villagers, so
 * it "wont target a cow over an attacking enemy". Mobs ATTACKING the player (the server's list, {@link #onThreats})
 * come first: the auto lock takes the nearest attacker before the nearest anything else, and leaves a calm target it
 * picked for an attacker as soon as one shows up. A target is otherwise kept while it stays valid, so the lock does not
 * jump between two mobs standing at the same distance. Middle mouse steps to the next one by how close it is to the
 * crosshair, and a target picked that way is kept.
 * <h2>Middle mouse while charging</h2> Nov 21, [stated] "The manual charging and target change is the signal 'hey I
 * want to shoot this' so they can shoot a block or a creature they are looking at." While the player holds a charge of
 * their own, middle mouse does not step through the targets: it locks onto whatever living thing is under the crosshair
 * - a cow, a villager, anything, the blacklist included - or, if the crosshair is on a block or the sky, drops the lock
 * so the bolt goes where they look, and nothing is picked up again until the shot is gone ({@link #aimAtCrosshair}).
 * Either way it never fires at the target the lock had before.
 * <h2>The lock</h2> [stated] about a second for the triangle to close; the lock sound plays as it does. Only a LOCKED
 * target is fired at - before that a shot goes where the player is looking.
 * <h2>The helmet</h2> [stated] Nov 18: the targeting is only for a player wearing the predator helmet. Without it there
 * is no target, no lock and no lasers, middle mouse picks blocks as normal, and the shot goes where the player looks
 * when the button is let go.
 * <h2>The trigger</h2> [stated] hold right-click to charge, let go to fire. The worn gauntlet's right-click arms it -
 * that click only reaches the gauntlet once the main hand has passed on it - and the button is then followed here.
 */
public final class ShoulderCasterClient {

    /** [stated] in front of the player: how far off the crosshair a mob may be and still be picked up, degrees. */
    private static final double ACQUIRE_HALF_ANGLE = 60.0D;

    /** A target already held is kept out to here, so turning a little does not drop it, degrees. */
    private static final double KEEP_HALF_ANGLE = 85.0D;

    private static int targetId = -1;

    private static int lockTicks;

    private static boolean manual;

    private static int sentTarget = -1;

    private static boolean sentLocked;

    private static boolean armed;

    private static boolean charging;

    private static boolean sparkling;

    private static int chargeTicks;

    /** Nov 21 - the current charge was started by auto fire, not the button. */
    private static boolean autoCharge;

    /** Nov 21 - ticks auto fire waits after a shot before it may press again. */
    private static int autoPause;

    /** Long enough for the server's fire cooldown to reach the client first. */
    private static final int AUTO_PAUSE_TICKS = 10;

    private static @Nullable ClientLevel lastLevel;

    /** Nov 21 - the locking-on sound while the triangle closes, kept so it can be cut if the target is lost first. */
    private static @Nullable SoundInstance lockingSound;

    /**
     * Nov 21 - the target was picked by middle mouse during a charge (see {@link #aimAtCrosshair}): it is kept whatever
     * it is, while it lives and stays in range, until the charge ends.
     */
    private static boolean forced;

    /**
     * Nov 21 - middle mouse during a charge found no creature under the crosshair: no target at all until the charge
     * ends, so the bolt goes where the player looks.
     */
    private static boolean lookShot;

    /** Nov 21 - how often the lock looks for a target while it has none, ticks. */
    private static final int EMPTY_LOOK_TICKS = 3;

    /** Nov 21 - how often a held calm target is checked against a newly arrived attacker, ticks. */
    private static final int ATTACKER_LOOK_TICKS = 5;

    /** Nov 21 - the entities attacking the player, from the server (see {@link #onThreats}). */
    private static final Set<Integer> THREATS = new HashSet<>();

    private ShoulderCasterClient() {
        throw new UnsupportedOperationException();
    }

    /**
     * The worn gauntlet's right-click reached the shoulder caster.
     *
     * @param player the player
     */
    public static void onUse(Player player) {
        if (player == Minecraft.getInstance().player) {
            armed = true;
        }
    }

    /**
     * Nov 20 - whether right-click is held on the shoulder caster. While it is, vanilla's own held-button repeat must
     * not use the gauntlet again: every repeat (each 4 ticks) re-ran the item's use and vanilla's {@code itemUsed}
     * dropped and raised the gauntlet arm, so holding to charge made it [stated] "geek as if pressed multiple times".
     * MixinMinecraft_HandCaster skips the repeat while this is true; letting go clears it.
     *
     * @param player the player, or null
     * @return true from the click that arms the charge until the button is let go
     */
    public static boolean holdsTrigger(@Nullable Player player) {
        return armed && isActive(player);
    }

    /**
     * {@return whether the shoulder caster is up: a gauntlet worn, the caster selected and loaded}
     *
     * @param player the player, or null
     */
    public static boolean isActive(@Nullable Player player) {
        return player != null && ShoulderCaster.activeSlot(GauntletItem.equipped(player)) >= 0;
    }

    /**
     * {@return whether middle mouse is the caster's - the caster is up and the helmet is on, so it switches targets
     * instead of picking blocks}
     *
     * @param player the player, or null
     */
    public static boolean ownsMiddleMouse(@Nullable Player player) {
        return isActive(player) && ShoulderCaster.hasTargeting(player);
    }

    /** {@return the target's entity id, or -1} */
    public static int targetId() {
        return targetId;
    }

    /** {@return whether the lock has closed} */
    public static boolean isLocked() {
        return targetId >= 0 && lockTicks >= ShoulderCaster.LOCK_TICKS;
    }

    /**
     * {@return how far the lock has closed, 0 to 1}
     *
     * @param partialTick the frame's partial tick
     */
    public static float lockProgress(float partialTick) {
        if (targetId < 0) {
            return 0.0F;
        }

        return Mth.clamp((lockTicks + (isLocked() ? 0.0F : partialTick)) / ShoulderCaster.LOCK_TICKS, 0.0F, 1.0F);
    }

    /**
     * Once a client tick.
     *
     * @param minecraft the client
     */
    public static void clientTick(Minecraft minecraft) {
        var player = minecraft.player;

        if (minecraft.level != lastLevel) {
            lastLevel = minecraft.level;
            ShoulderCasterState.clear();
            ShoulderCasterAnimator.clear();
            targetId = -1;
            sentTarget = -1;
            sentLocked = false;
            charging = false;
            autoCharge = false;
            autoPause = 0;
            armed = false;
            lockingSound = null;
            forced = false;
            lookShot = false;
            THREATS.clear();
        }

        if (player == null) {
            return;
        }

        if (!isActive(player) || !player.isAlive()) {
            if (charging) {
                endCharge(C2SShoulderCasterPayload.CANCEL);
            }

            armed = false;
            setTarget(-1, false);
            report();
            return;
        }

        updateTarget(minecraft, player);
        report();
        updateTrigger(minecraft, player);
    }

    /**
     * Nov 21 - the server's list of who is attacking the player (ShoulderCaster#threats): what the auto lock puts first
     * and the only thing auto fire shoots at.
     *
     * @param entityIds the attackers
     */
    public static void onThreats(Collection<Integer> entityIds) {
        THREATS.clear();
        THREATS.addAll(entityIds);
    }

    /** {@return whether the entity is attacking the player} From the server's list. */
    public static boolean isAttacking(int entityId) {
        return entityId >= 0 && THREATS.contains(entityId);
    }

    /** Middle mouse: the next target, by how close it is to the crosshair. */
    public static void cycleTarget() {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;

        if (player == null || minecraft.level == null || !ShoulderCaster.hasTargeting(player)) {
            return;
        }

        // Nov 21 - [stated] during the player's own charge, middle mouse means "I want to shoot THIS".
        if (charging && !autoCharge) {
            aimAtCrosshair(player);
            return;
        }

        var candidates = candidates(player, ACQUIRE_HALF_ANGLE);

        if (candidates.isEmpty()) {
            return;
        }

        var look = player.getViewVector(1.0F);
        var eye = player.getEyePosition();
        candidates.sort(Comparator.comparingDouble(entity -> -look.dot(entity.getBoundingBox().getCenter().subtract(eye).normalize())));

        var index = -1;

        for (var i = 0; i < candidates.size(); i++) {
            if (candidates.get(i).getId() == targetId) {
                index = i;
                break;
            }
        }

        var next = candidates.get((index + 1) % candidates.size());
        manual = true;
        setTarget(next.getId(), true);
        report();
    }

    /**
     * Nov 21 - middle mouse during the player's own charge (see the class notes): the living thing under the crosshair,
     * within reach and in front of the first block in the way, becomes the target - kept whatever it is until the
     * charge ends. Nothing there - a block, the sky - and the lock is dropped for the rest of the charge, so the bolt
     * goes where the player looks. Picking the target already locked keeps its lock.
     */
    private static void aimAtCrosshair(Player player) {
        var eye = player.getEyePosition();
        var reach = player.getViewVector(1.0F).scale(ShoulderCaster.TARGET_RANGE);
        var end = eye.add(reach);
        var block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));

        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }

        var hit = ProjectileUtil.getEntityHitResult(
            player,
            eye,
            end,
            player.getBoundingBox().expandTowards(reach).inflate(1.0D),
            entity -> entity instanceof LivingEntity living && living != player && living.isAlive() && !living.isSpectator()
                && !(living instanceof ArmorStand),
            eye.distanceToSqr(end)
        );

        if (hit != null && hit.getEntity() instanceof LivingEntity living) {
            forced = true;
            lookShot = false;
            setTarget(living.getId(), living.getId() != targetId);
            manual = true;
        } else {
            forced = false;
            lookShot = true;
            setTarget(-1, false);
        }

        report();
    }

    /** Nov 21 - the charge is over: a middle-mouse pick made during it lasts no longer than the shot. */
    private static void endAim() {
        forced = false;
        lookShot = false;
    }

    private static void updateTarget(Minecraft minecraft, Player player) {
        // [stated] no helmet, no targeting.
        if (!ShoulderCaster.hasTargeting(player)) {
            endAim();
            setTarget(-1, false);
            return;
        }

        // Nov 21 - the player pointed at a block or the sky mid-charge: nothing is locked until the shot is gone.
        if (lookShot) {
            setTarget(-1, false);
            return;
        }

        var current = targetId >= 0 && minecraft.level.getEntity(targetId) instanceof LivingEntity living ? living : null;

        // Nov 21 - a target picked mid-charge is kept whatever it is - a cow, a villager - while it lives and is in
        // reach.
        var keep = forced
            ? current != null && current.isAlive()
                && current.distanceToSqr(player) <= ShoulderCaster.TARGET_RANGE * ShoulderCaster.TARGET_RANGE
            : current != null && isValid(player, current, KEEP_HALF_ANGLE);

        if (!keep) {
            forced = false;
            current = null;
        }

        // Nov 21 - [stated] auto lock "wont target a cow over an attacking enemy": a calm target the lock picked by
        // itself gives way to an attacker as soon as one is in reach. One the player picked with middle mouse is kept.
        // (Check pass: that look - every mob in reach, each with a sight line - runs every 5th tick while a calm target
        // is held, not every tick; the attacker list itself only changes 4 times a second.)
        var lookAgain = current == null
            || !manual && !isAttacking(current.getId()) && !THREATS.isEmpty() && player.tickCount % ATTACKER_LOOK_TICKS == 0;

        // Nov 21 (check pass) - with nothing locked, the look for a target - every mob in reach, each with a sight line
        // - runs every 3rd tick rather than every tick; a lock just lost still looks again straight away.
        if (current == null && targetId < 0 && player.tickCount % EMPTY_LOOK_TICKS != 0) {
            return;
        }

        if (lookAgain) {
            var best = candidates(player, ACQUIRE_HALF_ANGLE).stream()
                .min(
                    Comparator.<LivingEntity>comparingInt(entity -> isAttacking(entity.getId()) ? 0 : 1)
                        .thenComparingDouble(entity -> entity.distanceToSqr(player))
                )
                .orElse(null);

            if (current == null) {
                manual = false;
                current = best;
            } else if (best != null && isAttacking(best.getId())) {
                current = best;
            }
        }

        if (current == null) {
            setTarget(-1, false);
            return;
        }

        if (current.getId() != targetId) {
            setTarget(current.getId(), true);
        }

        if (lockTicks < ShoulderCaster.LOCK_TICKS) {
            // Nov 21 - [stated] "locking on is when the triangle is coming together": his locking sound starts as the
            // triangle starts closing, and "Lock on is when its successful": the lock sound as it closes.
            if (lockTicks == 0) {
                stopLockingSound();
                lockingSound = SimpleSoundInstance.forUI(PredatorSoundEvents.SHOULDER_CASTER_LOCKING.get(), 1.0F);
                minecraft.getSoundManager().play(lockingSound);
            }

            lockTicks++;

            if (lockTicks == ShoulderCaster.LOCK_TICKS) {
                stopLockingSound();
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(PredatorSoundEvents.SHOULDER_CASTER_LOCK.get(), 1.0F));
            }
        }
    }

    private static void setTarget(int id, boolean reset) {
        if (id != targetId || reset) {
            // A lock that had not closed is abandoned - its locking sound with it.
            if (lockTicks < ShoulderCaster.LOCK_TICKS) {
                stopLockingSound();
            }

            lockTicks = 0;
        }

        targetId = id;

        if (id < 0) {
            manual = false;
        }
    }

    private static void stopLockingSound() {
        if (lockingSound != null) {
            Minecraft.getInstance().getSoundManager().stop(lockingSound);
            lockingSound = null;
        }
    }

    /** Tells the server when the target or its lock changes - the only time it needs to know. */
    private static void report() {
        var locked = isLocked();

        if (targetId != sentTarget || locked != sentLocked) {
            sentTarget = targetId;
            sentLocked = locked;
            send(new C2SShoulderCasterPayload(C2SShoulderCasterPayload.TARGET, targetId, locked));
        }
    }

    private static List<LivingEntity> candidates(Player player, double halfAngle) {
        var level = player.level();
        var box = player.getBoundingBox().inflate(ShoulderCaster.TARGET_RANGE);
        return new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, box, entity -> isValid(player, entity, halfAngle)));
    }

    /**
     * What the lock may pick: attackers and potential threats ({@link #isPotentialThreat}), never your own tamed
     * animals or teammates; in range, in sight, and in front.
     */
    private static boolean isValid(Player player, LivingEntity entity, double halfAngle) {
        if (entity == player || !entity.isAlive() || entity.isSpectator() || entity instanceof ArmorStand || entity.isInvisibleTo(player)) {
            return false;
        }

        if (entity.distanceToSqr(player) > ShoulderCaster.TARGET_RANGE * ShoulderCaster.TARGET_RANGE || player.isAlliedTo(entity)) {
            return false;
        }

        if (entity instanceof OwnableEntity owned && player.getUUID().equals(owned.getOwnerUUID())) {
            return false;
        }

        // ⚠ Nov 21 - mob.getTarget() was checked here before. It is always null on a client - a mob's target is never
        // synced - so it never counted for anything; attackers now come from the server's list.
        if (!isAttacking(entity.getId()) && !isPotentialThreat(entity)) {
            return false;
        }

        var to = entity.getBoundingBox().getCenter().subtract(player.getEyePosition());
        var angle = Math.toDegrees(Math.acos(Mth.clamp(player.getViewVector(1.0F).dot(to.normalize()), -1.0D, 1.0D)));

        return angle <= halfAngle && player.hasLineOfSight(entity);
    }

    /**
     * Nov 21 - [stated] "monsters and potential threats like marines or creatures that can attack you back": monsters;
     * neutral mobs (wolves, endermen, iron golems, bees); anything that can shoot or has an attack (marines, goats,
     * pandas, llamas); and other players not in creative. Not animals with no attack (cows, sheep, pigs), and not the
     * blacklist - mobs whose attack is never used on a player, and the player's own people (villagers, colonists,
     * worshippers). A pack can add to either side: {@link PredatorEntityTypeTags#SHOULDER_CASTER_IGNORED} and
     * {@link PredatorEntityTypeTags#SHOULDER_CASTER_TARGETS}. Whether one is actually ATTACKING is a separate question,
     * answered by the server ({@link #isAttacking}).
     *
     * @param entity the entity
     */
    private static boolean isPotentialThreat(LivingEntity entity) {
        if (entity instanceof Player other) {
            return !other.isCreative();
        }

        var type = entity.getType();

        if (type.is(PredatorEntityTypeTags.SHOULDER_CASTER_TARGETS)) {
            return true;
        }

        if (type.is(PredatorEntityTypeTags.SHOULDER_CASTER_IGNORED)) {
            return false;
        }

        // The attack damage attribute is part of every entity's attribute map on the client too - the defaults come
        // from the type, not from the server - and it is what any mob that can hit needs to hit at all.
        return entity instanceof Enemy || entity instanceof NeutralMob || entity instanceof RangedAttackMob
            || entity instanceof Mob && entity.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE);
    }

    private static void updateTrigger(Minecraft minecraft, Player player) {
        var down = minecraft.options.keyUse.isDown() && minecraft.screen == null;

        if (!down) {
            armed = false;
        }

        var gauntlet = GauntletItem.equipped(player);
        var caster = ShoulderCaster.loadedCaster(gauntlet);
        var ready = HandCasterItem.shots(caster) > 0 && !player.getCooldowns().isOnCooldown(caster.getItem());

        // Nov 21 - [stated] auto fire "locks on and auto charges and shoot": while locked, with the mask on, it presses
        // the trigger itself, holds it to a full charge, and lets go - the same PRESS/RELEASE the button sends, so the
        // server checks it like any shot. A short pause after each shot lets the server's cooldown reach this client
        // before the next press, so it never charges a shot the server would refuse. [stated] it fires "onto enemies
        // actively attacking you so like for example ghasts. This way you dont start fights with marines accidentally":
        // only a locked target the server says is attacking the player is fired on. A calm one stays locked for the
        // player to fire at, or not.
        var auto = ShoulderCaster.mode(gauntlet) == CasterTargetingMode.AUTO_FIRE && ShoulderCaster.hasTargeting(player)
            && isLocked() && isAttacking(targetId) && minecraft.screen == null;

        if (autoPause > 0) {
            autoPause--;
        }

        if (!charging && armed && down) {
            startCharge(ready, false);
            return;
        }

        if (!charging && auto && ready && autoPause == 0) {
            startCharge(true, true);
            return;
        }

        // The player's own hold takes over an automatic charge: it then fires when they let go.
        if (charging && autoCharge && armed && down) {
            autoCharge = false;
        }

        if (charging && autoCharge) {
            if (!auto) {
                // The lock was lost, the target stopped attacking, or the mode changed before the charge was full:
                // nothing fires.
                endCharge(C2SShoulderCasterPayload.CANCEL);
                return;
            }

            if (chargeTicks >= HandCasterItem.chargeTicks(caster, player)) {
                endCharge(C2SShoulderCasterPayload.RELEASE);
                autoPause = AUTO_PAUSE_TICKS;
                return;
            }
        } else if (charging && !down) {
            endCharge(minecraft.screen == null ? C2SShoulderCasterPayload.RELEASE : C2SShoulderCasterPayload.CANCEL);
            return;
        }

        if (charging && sparkling) {
            chargeTicks++;
            var progress = Math.min(1.0F, (float) chargeTicks / HandCasterItem.chargeTicks(caster, player));
            // The shooter's own sparks, at the shoulder - the server sends its copy to everyone else.
            HandCasterClient.spawnSparksAt(minecraft, ShoulderCasterState.muzzle(player, 1.0F), progress);
        }
    }

    private static void startCharge(boolean ready, boolean automatic) {
        charging = true;
        autoCharge = automatic;
        chargeTicks = 0;
        sparkling = ready;
        send(C2SShoulderCasterPayload.of(C2SShoulderCasterPayload.PRESS));
    }

    private static void endCharge(int action) {
        endAim();
        charging = false;
        autoCharge = false;
        sparkling = false;
        send(C2SShoulderCasterPayload.of(action));
    }

    private static void send(C2SShoulderCasterPayload payload) {
        Predator.MOD.networking().sendToServer(payload);
    }
}
