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
 * The shoulder caster on the shooter's own client: target, lock, trigger and middle mouse. Targeting needs the predator
 * helmet. The auto lock picks threats within 32 blocks, in sight and in front, attackers first, and keeps a target
 * while it stays valid; middle mouse steps targets, or during a charge locks whatever is under the crosshair (or
 * nothing, to shoot where the player looks). The lock closes in {@code ShoulderCaster.LOCK_TICKS}; only a locked target
 * is fired at. Hold right-click to charge, let go to fire.
 */
public final class ShoulderCasterClient {

    /** How far off the crosshair a mob may be and still be picked up, degrees. */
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

    /** The current charge was started by auto fire, not the button. */
    private static boolean autoCharge;

    /** Ticks auto fire waits after a shot before it may press again. */
    private static int autoPause;

    /** Long enough for the server's fire cooldown to reach the client first. */
    private static final int AUTO_PAUSE_TICKS = 10;

    private static @Nullable ClientLevel lastLevel;

    /** The locking-on sound while the triangle closes, kept so it can be cut if the target is lost first. */
    private static @Nullable SoundInstance lockingSound;

    /**
     * The target was picked by middle mouse during a charge (see {@link #aimAtCrosshair}): kept whatever it is, while
     * it lives and stays in range, until the charge ends.
     */
    private static boolean forced;

    /**
     * Middle mouse during a charge found no creature: no target until the charge ends, so the bolt follows the look.
     */
    private static boolean lookShot;

    /** How often the lock looks for a target while it has none, ticks. */
    private static final int EMPTY_LOOK_TICKS = 3;

    /** How often a held calm target is checked against a newly arrived attacker, ticks. */
    private static final int ATTACKER_LOOK_TICKS = 5;

    /** The entities attacking the player, from the server (see {@link #onThreats}). */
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
     * Whether right-click is held on the shoulder caster. MixinMinecraft_HandCaster skips vanilla's held-button repeat
     * while this is true, or each repeat re-uses the gauntlet and jerks its arm.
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
     * The server's list of who is attacking the player: what the auto lock puts first and the only thing auto fire
     * shoots at.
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

        // During the player's own charge, middle mouse means "shoot this".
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
     * Middle mouse during the player's own charge: the living thing under the crosshair becomes the target until the
     * charge ends. On a block or the sky the lock is dropped for the rest of the charge. Re-picking the locked target
     * keeps its lock.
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

    /** The charge is over: a middle-mouse pick made during it lasts no longer than the shot. */
    private static void endAim() {
        forced = false;
        lookShot = false;
    }

    private static void updateTarget(Minecraft minecraft, Player player) {
        // No helmet, no targeting.
        if (!ShoulderCaster.hasTargeting(player)) {
            endAim();
            setTarget(-1, false);
            return;
        }

        // The player pointed at a block or the sky mid-charge: nothing is locked until the shot is gone.
        if (lookShot) {
            setTarget(-1, false);
            return;
        }

        var current = targetId >= 0 && minecraft.level.getEntity(targetId) instanceof LivingEntity living ? living : null;

        // A target picked mid-charge is kept whatever it is, while it lives and is in reach.
        var keep = forced
            ? current != null && current.isAlive()
                && current.distanceToSqr(player) <= ShoulderCaster.TARGET_RANGE * ShoulderCaster.TARGET_RANGE
            : current != null && isValid(player, current, KEEP_HALF_ANGLE);

        if (!keep) {
            forced = false;
            current = null;
        }

        // A calm target the lock picked itself gives way to an attacker in reach; one picked with middle mouse is
        // kept. The look is costly (a sight line per mob), so it runs every ATTACKER_LOOK_TICKS.
        var lookAgain = current == null
            || !manual && !isAttacking(current.getId()) && !THREATS.isEmpty() && player.tickCount % ATTACKER_LOOK_TICKS == 0;

        // With nothing locked, look only every EMPTY_LOOK_TICKS; a lock just lost still looks again straight away.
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
            // The locking sound plays while the triangle closes; the lock sound once it has closed.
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

        // Not mob.getTarget(): a mob's target is never synced, so it is always null here. Attackers come from the
        // server.
        if (!isAttacking(entity.getId()) && !isPotentialThreat(entity)) {
            return false;
        }

        var to = entity.getBoundingBox().getCenter().subtract(player.getEyePosition());
        var angle = Math.toDegrees(Math.acos(Mth.clamp(player.getViewVector(1.0F).dot(to.normalize()), -1.0D, 1.0D)));

        return angle <= halfAngle && player.hasLineOfSight(entity);
    }

    /**
     * Whether the auto lock may pick this: monsters, neutral mobs, anything with a ranged or melee attack, and players
     * not in creative. Never harmless animals or the blacklist. Packs extend either side with
     * {@link PredatorEntityTypeTags#SHOULDER_CASTER_IGNORED} and
     * {@link PredatorEntityTypeTags#SHOULDER_CASTER_TARGETS}. Whether it is actually attacking is the server's call
     * ({@link #isAttacking}).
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

        // The attack damage attribute exists client-side too (defaults come from the type), and any mob that hits has
        // it.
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

        // Auto fire: while locked on a target the server says is attacking, press, hold to full charge and release,
        // the same packets as the button. A short pause after each shot lets the server's cooldown arrive first. Calm
        // targets stay locked but are never auto-fired on.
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
