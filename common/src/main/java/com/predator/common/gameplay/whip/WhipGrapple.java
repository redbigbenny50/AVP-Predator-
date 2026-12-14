package com.predator.common.gameplay.whip;

import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The pull, run from the player's tick: reel the player to a block anchor, or yank a mob to the player. Kept in a plain
 * server-side map rather than on the player, so the whip can be removed without touching the player class.
 */
public final class WhipGrapple {

    /** Live hooks, by owner. Server thread only; cleared when a hook dies. */
    private static final Map<UUID, WhipHookEntity> ACTIVE = new HashMap<>();

    /** Players owed fall-damage immunity, by the game time it expires. Server thread only. */
    private static final Map<UUID, Long> FALL_GRACE = new HashMap<>();

    /**
     * Client thread only: the hooks this client can see, by owner entity id, filled by each hook's own client tick. In
     * single player the client must never touch the server maps above: they are plain maps on another thread.
     */
    private static final Map<Integer, WhipHookEntity> CLIENT_ACTIVE = new HashMap<>();

    /** How far past the anchor still counts as "arrived" rather than "let it pull me back", blocks. */
    private static final double OVERSHOOT_RANGE = 6.0D;

    private WhipGrapple() {
        throw new UnsupportedOperationException();
    }

    public static void register(LivingEntity owner, WhipHookEntity hook) {
        if (owner.level().isClientSide) {
            return;
        }

        ACTIVE.put(owner.getUUID(), hook);
    }

    /** {@return the owner's live hook} On the client, the one the client sees (for the whip's model). */
    public static @Nullable WhipHookEntity hookOf(LivingEntity owner) {
        if (owner.level().isClientSide) {
            return clientHookOf(owner);
        }

        var hook = ACTIVE.get(owner.getUUID());

        if (hook != null && !hook.isAlive()) {
            ACTIVE.remove(owner.getUUID());
            return null;
        }

        return hook;
    }

    /** A hook's client tick: note it under its owner, so the whip's model can tell the chain is out. */
    public static void noteClientHook(LivingEntity owner, WhipHookEntity hook) {
        // Hooks that died unasked about would hold on to their level: drop them as the map grows.
        if (CLIENT_ACTIVE.size() > 16) {
            CLIENT_ACTIVE.values().removeIf(old -> !old.isAlive());
        }

        CLIENT_ACTIVE.put(owner.getId(), hook);
    }

    private static @Nullable WhipHookEntity clientHookOf(LivingEntity owner) {
        var hook = CLIENT_ACTIVE.get(owner.getId());

        if (hook != null && (!hook.isAlive() || hook.level() != owner.level() || hook.getOwner() != owner)) {
            CLIENT_ACTIVE.remove(owner.getId());
            return null;
        }

        return hook;
    }

    /** Entity ids are per world: forget the client's hooks on leaving one. */
    public static void clearClient() {
        CLIENT_ACTIVE.clear();
    }

    /** {@return whether this player currently has a hook out} Public for the gauntlet, which fires the hook. */
    public static boolean isGrappling(LivingEntity owner) {
        return hookOf(owner) != null;
    }

    /**
     * Fires the hook. {@return whether it left the gauntlet} Called by the gauntlet's launcher, which applies its own
     * cooldown, so this sets none.
     */
    public static boolean fire(Level level, Player player) {
        if (level.isClientSide || isGrappling(player)) {
            return false;
        }

        var hook = new WhipHookEntity(level, player, ItemStack.EMPTY);

        level.addFreshEntity(hook);
        register(player, hook);
        level.playSound(
            null,
            player.blockPosition(),
            PredatorSoundEvents.GRAPPLE_CHAIN_DEPLOY.get(),
            SoundSource.PLAYERS,
            1.0F,
            1.0F
        );

        return true;
    }

    public static void release(LivingEntity owner) {
        if (owner.level().isClientSide) {
            return;
        }

        var hook = ACTIVE.remove(owner.getUUID());

        if (hook != null) {
            hook.discard();

            // Here, not at the call sites: every ending routes through release(), so the chain winds in exactly once.
            owner.level()
                .playSound(
                    null,
                    owner.blockPosition(),
                    PredatorSoundEvents.GRAPPLE_CHAIN_RETRACT.get(),
                    net.minecraft.sounds.SoundSource.PLAYERS,
                    1.0F,
                    1.0F
                );
        }

        grantFallGrace(owner);
    }

    /**
     * A mob's grapple (the yautja's chain whip): the same hook and yank as the player's, aimed at its target rather
     * than along its look. {@code shoot} replaces the launch velocity the hook's constructor set.
     */
    public static boolean fireAt(Level level, LivingEntity owner, LivingEntity target) {
        return fireAt(level, owner, target, new Vec3(target.getX(), target.getY(0.5D), target.getZ()));
    }

    /** As {@link #fireAt(Level, LivingEntity, LivingEntity)}, aimed at a chosen point (a led shot at a flyer). */
    public static boolean fireAt(Level level, LivingEntity owner, LivingEntity target, Vec3 aimPoint) {
        if (level.isClientSide || isGrappling(owner)) {
            return false;
        }

        var hook = new WhipHookEntity(level, owner, ItemStack.EMPTY);
        var aim = aimPoint.subtract(hook.position());

        hook.shoot(aim.x, aim.y, aim.z, WhipTuning.HOOK_SPEED, 0.0F);
        level.addFreshEntity(hook);
        register(owner, hook);
        level.playSound(
            null,
            owner.blockPosition(),
            PredatorSoundEvents.GRAPPLE_CHAIN_DEPLOY.get(),
            owner.getSoundSource(),
            1.0F,
            1.0F
        );

        return true;
    }

    /**
     * A mob's grapple, per tick: yank what it hooked (pull enemies in, or over trip mines). A mob never reels itself
     * in: where a player would be pulled to a block or a too-heavy catch, a yautja lets go.
     */
    public static void tickMob(LivingEntity owner) {
        var hook = hookOf(owner);

        if (hook == null || !hook.isAnchored()) {
            return;
        }

        var hooked = hook.anchoredEntity();

        // A player is never too heavy for a yautja's chain, whatever their knockback resistance.
        if (hooked != null && (!hook.isTooHeavy() || hooked instanceof Player)) {
            yank(owner, hooked);

            return;
        }

        release(owner);
    }

    /** The hop that lifts a grounded target so it is not dragged along the floor; only while it is on the ground. */
    private static final double GROUND_HOP = 0.25D;

    /**
     * The chain lets go on its own after this. At the yank's 1.35 blocks a tick even a catch at the full 32-block range
     * arrives well inside it; anything still hanging on is stuck.
     */
    public static int MAX_YANK_TICKS = 60;

    public static void grantFallGrace(LivingEntity owner) {
        if (owner.level().isClientSide) {
            return;
        }

        var now = owner.level().getGameTime();

        // Entries go only when asked about, and a yautja that let go may never be; drop the expired ones as it grows.
        if (FALL_GRACE.size() > 64) {
            FALL_GRACE.values().removeIf(until -> until < now || until > now + WhipTuning.FALL_GRACE_TICKS);
        }

        FALL_GRACE.put(owner.getUUID(), now + WhipTuning.FALL_GRACE_TICKS);
    }

    /** Server only: the client never deals fall damage itself, so it never needs to ask. */
    public static boolean hasFallGrace(LivingEntity owner) {
        if (owner.level().isClientSide) {
            return false;
        }

        var until = FALL_GRACE.get(owner.getUUID());

        if (until == null) {
            return false;
        }

        if (owner.level().getGameTime() > until) {
            FALL_GRACE.remove(owner.getUUID());
            return false;
        }

        return true;
    }

    /** Called every server tick for a player holding a live hook. */
    public static void tick(Player player) {
        var hook = hookOf(player);

        if (hook == null || !hook.isAnchored()) {
            return;
        }

        var hooked = hook.anchoredEntity();

        if (hooked != null && !hook.isTooHeavy()) {
            yank(player, hooked);
            return;
        }

        reel(player, hook.position());
    }

    /**
     * Drags what the hook bit toward whoever threw it, in all three directions, so a creature above comes down. The
     * small lift off the floor applies only while it is on the ground and not above the thrower, and the chain lets go
     * after {@link #MAX_YANK_TICKS} as a backstop. The yautja's whip uses the same pull.
     */
    private static void yank(LivingEntity player, LivingEntity hooked) {
        var toPlayer = player.position().subtract(hooked.position());
        var hook = hookOf(player);

        if (toPlayer.lengthSqr() < 4.0D || hook != null && hook.tickCount > MAX_YANK_TICKS) {
            WhipGrapple.release(player);
            return;
        }

        var pull = toPlayer.normalize().scale(WhipTuning.YANK_STRENGTH);
        var lift = hooked.onGround() && toPlayer.y > -1.0D ? Math.max(pull.y, GROUND_HOP) : pull.y;

        hooked.setDeltaMovement(pull.x, lift, pull.z);
        hooked.hurtMarked = true;
        hooked.hasImpulse = true;
    }

    /**
     * The player goes to the anchor and, on arrival, is boosted up onto the blocks above instead of sliding down the
     * face.
     */
    private static void reel(Player player, Vec3 anchor) {
        var toAnchor = anchor.subtract(player.position());
        var distance = toAnchor.length();

        player.fallDistance = 0.0F;
        grantFallGrace(player);

        // The arrival window scales with speed: checked once a tick, a fixed window can be jumped clean over, and the
        // pull
        // then reverses like a rubber band.
        var speed = player.getDeltaMovement().length();
        var arrival = Math.max(WhipTuning.ARRIVAL_DISTANCE, speed);

        // Past it counts as arrived too: once the anchor is behind you the rope has done its job, and pulling again
        // can only drag you back.
        var overshot = speed > 1.0E-4D && player.getDeltaMovement().dot(toAnchor) < 0.0D && distance < OVERSHOOT_RANGE;

        if (distance <= arrival || overshot) {
            var forward = toAnchor.lengthSqr() < 1.0E-4D ? player.getLookAngle() : toAnchor.normalize();

            player.setDeltaMovement(
                player.getDeltaMovement().x + forward.x * WhipTuning.LEDGE_FORWARD,
                WhipTuning.LEDGE_BOOST,
                player.getDeltaMovement().z + forward.z * WhipTuning.LEDGE_FORWARD
            );
            player.hurtMarked = true;
            WhipGrapple.release(player);
            return;
        }

        // Set the velocity, do not add to it: adding compounds every tick and blows through the arrival window.
        var strength = player.isShiftKeyDown() ? WhipTuning.REEL_CROUCH_SCALE : 1.0D;
        var wanted = Math.min(WhipTuning.REEL_MAX_SPEED, WhipTuning.REEL_STRENGTH * distance + WhipTuning.REEL_MIN_SPEED);
        var pull = toAnchor.normalize().scale(wanted * strength);

        // Pinned against a face by a level grapple: add lift so the player rides up it into the arrival boost.
        if (player.horizontalCollision) {
            pull = new Vec3(pull.x, Math.max(pull.y, WhipTuning.REEL_WALL_CLIMB), pull.z);
        }

        // Keep the vertical component of gravity out of it while reeling, so a long horizontal pull does not sag.
        player.setDeltaMovement(pull);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    /**
     * Server stopped: forget everything. These are game times from this world; a different single-player world would
     * read them as still live.
     */
    public static void clear() {
        ACTIVE.clear();
        FALL_GRACE.clear();
    }
}
