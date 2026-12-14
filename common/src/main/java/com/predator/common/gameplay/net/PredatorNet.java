package com.predator.common.gameplay.net;

import com.predator.Predator;
import com.predator.PredatorResources;
import com.predator.common.network.packet.S2CNetStatePayload;
import com.predator.common.registry.tag.PredatorEntityTypeTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Which mobs and players are caught in a net. The net only makes its target immobile; it does nothing about dragging,
 * so avp_alien's capture chain (which only pushes with velocity) still moves a netted mob. Kept in a server map plus a
 * payload rather than synced entity data, since a net catches any mod's mob.
 */
public final class PredatorNet {

    /**
     * Ticks a netted player stays caught before the net lets go. Mobs never time out: they roll to escape every
     * {@link NetEscape#ROLL_INTERVAL_TICKS} or end up captured.
     */
    public static final int ESCAPE_TICKS = 600;

    /** Sideways lurch of a struggle, blocks per tick. */
    public static double STRUGGLE_LURCH = 0.16D;

    /** Upward hop of a struggle when it has footing. */
    public static double STRUGGLE_HOP = 0.22D;

    /** Degrees of body twist per struggle. */
    public static float STRUGGLE_TWIST = 26.0F;

    /** How much of a struggle a captured creature manages: it has stopped fighting, it only shifts. */
    public static float CAPTURED_STRUGGLE_SCALE = 0.25F;

    /** Ticks a player is immune to the net after mashing free. */
    public static int ESCAPE_GRACE_TICKS = 20 * 90;

    /** Game time until which an entity cannot be netted again. Players only in practice. */
    private static final Map<UUID, Long> NET_IMMUNE_UNTIL = new HashMap<>();

    /**
     * Players in a net, by the game time it lets go. Game time, not tickCount, which restarts at 0 on a relog.
     */
    private static final Map<UUID, Long> NETTED = new HashMap<>();

    /**
     * The dimension each netted player was last seen in. The client drops its net state when it changes level, its own
     * included, so a netted player carried through a portal is told again (or they stand frozen with no struggle).
     */
    private static final Map<UUID, net.minecraft.resources.ResourceKey<Level>> NETTED_LEVEL = new HashMap<>();

    /**
     * Mobs that were already noAi before the net, so releasing one never unfreezes a deliberately disabled mob. Saved
     * with the mob (AvpNetWasNoAi, see MixinMob_NettedHold) and restored on load.
     */
    private static final Set<UUID> WAS_ALREADY_NO_AI = new HashSet<>();

    private static final ResourceLocation NET_SPEED_MODIFIER = PredatorResources.location("netted");

    private PredatorNet() {
        throw new UnsupportedOperationException();
    }

    /** {@return whether this entity is currently held in a net} */
    public static boolean isNetted(@Nullable Entity entity) {
        if (entity instanceof NettedMob netted) {
            return netted.avp_predator$isNetted();
        }

        // Players only: they are not Mobs, and a player's net is a short mash-out, never a capture.
        return entity != null && NETTED.containsKey(entity.getUUID());
    }

    /** {@return whether the net has closed for good on this creature} Players are never captured. */
    public static boolean isCaptured(@Nullable Entity entity) {
        return entity instanceof NettedMob netted && netted.avp_predator$isCaptured();
    }

    /** {@return whether this player is still inside the grace period from their last escape} */
    public static boolean hasEscapeGrace(Entity entity) {
        var until = NET_IMMUNE_UNTIL.get(entity.getUUID());

        if (until == null) {
            return false;
        }

        if (entity.level().getGameTime() >= until) {
            NET_IMMUNE_UNTIL.remove(entity.getUUID());

            return false;
        }

        return true;
    }

    /**
     * {@return whether a net can catch this at all} Any living entity, players included, unless it is in the
     * {@code avp_predator:net_immune} tag (avp_alien adds its harbingers, queens and empresses), already netted, or in
     * its escape grace period.
     */
    public static boolean canBeNetted(Entity entity) {
        return entity instanceof LivingEntity living
            && living.isAlive()
            && !living.getType().is(PredatorEntityTypeTags.NET_IMMUNE)
            && !isNetted(living)
            && !hasEscapeGrace(living);
    }

    public static void capture(LivingEntity living) {
        if (living.level().isClientSide || !canBeNetted(living)) {
            return;
        }

        // A mob has its AI held; a player has no AI to switch off, so it loses its walking speed instead.
        if (living instanceof Mob mob) {
            if (mob.isNoAi()) {
                WAS_ALREADY_NO_AI.add(mob.getUUID());
            }

            // Not setNoAi: noAi makes vanilla zero the velocity every tick, so it could neither be pushed nor struggle.
            // The hold is serverAiStep cancellation (MixinMob_NettedHold) plus this input clamp, as avp_alien holds an
            // incapacitated royal.
            silenceMovement(mob);
            mob.getNavigation().stop();

            var netted = (NettedMob) mob;

            netted.avp_predator$setNetted(true);
            netted.avp_predator$setFailedRolls(0);
            netted.avp_predator$setNextRollTime(living.level().getGameTime() + NetEscape.ROLL_INTERVAL_TICKS);

            // Small or passive creatures are captured outright, with no struggle.
            netted.avp_predator$setCaptured(NetEscape.capturedOnContact(living));

            // A captured creature is someone's livestock now: it must never wander off or despawn.
            mob.setPersistenceRequired();
        } else {
            holdStill(living);

            // Players stay in the timed map; everything else carries its own state.
            NETTED.put(living.getUUID(), living.level().getGameTime() + ESCAPE_TICKS);
        }

        // Horizontal only: the net stops it walking, not falling.
        living.setDeltaMovement(0.0, living.getDeltaMovement().y, 0.0);
        broadcast(living, true);
    }

    /** Stops a mob deciding to move, without taking it out of vanilla's movement pipeline. */
    private static void silenceMovement(Mob mob) {
        mob.getNavigation().stop();
        mob.setTarget(null);
        mob.setAggressive(false);
        mob.xxa = 0.0F;
        mob.yya = 0.0F;
        mob.zza = 0.0F;
        mob.setSpeed(0.0F);
        setGoapEnabled(mob, false);
    }

    /**
     * BLib runs its GOAP agent from {@code LivingEntity.tick}, not from {@code serverAiStep}, so cancelling the latter
     * does not stop a xenomorph planning. Disabling the agent is what actually holds one still.
     */
    private static void setGoapEnabled(Mob mob, boolean enabled) {
        if (mob instanceof com.blib.api.common.goap.v1.GOAPUser<?> user) {
            var agent = user.blib$getGOAPAgentOrNull();

            if (agent != null) {
                agent.setEnabled(enabled);
            }
        }
    }

    /**
     * The struggle: a netted mob lurches every few seconds as it fights the mesh. Works only because the hold does not
     * use noAi, which would wipe the velocity.
     */
    private static void struggle(LivingEntity living, float scale) {
        var random = living.getRandom();
        var angle = random.nextDouble() * Math.PI * 2.0;

        living.setDeltaMovement(
            Math.cos(angle) * STRUGGLE_LURCH * scale,
            living.onGround() ? STRUGGLE_HOP * scale : living.getDeltaMovement().y,
            Math.sin(angle) * STRUGGLE_LURCH * scale
        );
        living.hurtMarked = true;
        living.setYRot(living.getYRot() + (random.nextFloat() - 0.5F) * STRUGGLE_TWIST * scale);

        if (living.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            serverLevel.sendParticles(
                net.minecraft.core.particles.ParticleTypes.CRIT,
                living.getX(),
                living.getY() + living.getBbHeight() * 0.5,
                living.getZ(),
                3,
                living.getBbWidth() * 0.4,
                living.getBbHeight() * 0.3,
                living.getBbWidth() * 0.4,
                0.0
            );
        }
    }

    /**
     * One struggle, called from the mob's own tick every {@link NetEscape#ROLL_INTERVAL_TICKS}. A captured creature
     * only twitches. One still fighting rolls to escape; a failed roll costs it health, and
     * {@code NetEscape.ROLLS_BEFORE_CAPTURE} failures close the net for good.
     */
    public static void onStruggleTick(Mob mob) {
        var netted = (NettedMob) mob;

        if (netted.avp_predator$isCaptured()) {
            struggle(mob, CAPTURED_STRUGGLE_SCALE);
            return;
        }

        struggle(mob, 1.0F);

        if (mob.getRandom().nextFloat() < NetEscape.escapeChance(mob)) {
            release(mob);
            mob.level()
                .playSound(
                    null,
                    mob.blockPosition(),
                    net.minecraft.sounds.SoundEvents.LEASH_KNOT_BREAK,
                    net.minecraft.sounds.SoundSource.NEUTRAL,
                    1.0F,
                    1.0F
                );

            return;
        }

        // A failed roll hurts: 10% of max health or two hearts, whichever is less (NetEscape.struggleDamage).
        mob.hurt(mob.damageSources().generic(), NetEscape.struggleDamage(mob));

        var failed = netted.avp_predator$getFailedRolls() + 1;

        netted.avp_predator$setFailedRolls(failed);

        if (failed >= NetEscape.ROLLS_BEFORE_CAPTURE) {
            netted.avp_predator$setCaptured(true);
            mob.level()
                .playSound(
                    null,
                    mob.blockPosition(),
                    net.minecraft.sounds.SoundEvents.LEASH_KNOT_PLACE,
                    net.minecraft.sounds.SoundSource.NEUTRAL,
                    1.0F,
                    0.6F
                );
        }
    }

    /**
     * Pins a player in place: movement speed multiplied to zero (ADD_MULTIPLIED_TOTAL at -1), whatever potions they
     * have.
     */
    private static void holdStill(LivingEntity living) {
        var attribute = living.getAttribute(Attributes.MOVEMENT_SPEED);

        if (attribute != null && attribute.getModifier(NET_SPEED_MODIFIER) == null) {
            attribute.addTransientModifier(
                new AttributeModifier(NET_SPEED_MODIFIER, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            );
        }
    }

    /** Unconditional, or a leftover modifier would leave the player unable to walk. */
    private static void letGo(LivingEntity living) {
        var attribute = living.getAttribute(Attributes.MOVEMENT_SPEED);

        if (attribute != null) {
            attribute.removeModifier(NET_SPEED_MODIFIER);
        }
    }

    public static void release(LivingEntity living) {
        if (living instanceof NettedMob netted && netted.avp_predator$isNetted()) {
            netted.avp_predator$setNetted(false);
            netted.avp_predator$setCaptured(false);
            netted.avp_predator$setFailedRolls(0);
        } else if (NETTED.remove(living.getUUID()) == null) {
            return;
        } else {
            NETTED_LEVEL.remove(living.getUUID());
            // A released player gets a grace period, or the hunter would just net them again at once. Mobs need none.
            NET_IMMUNE_UNTIL.put(living.getUUID(), living.level().getGameTime() + ESCAPE_GRACE_TICKS);
        }

        if (living instanceof Mob mob) {
            // Hand the GOAP agent back unless Veritanium Shackles still hold it, and clear any noAi flag left by an
            // older net, but only if the net was what took the AI away.
            setGoapEnabled(mob, !com.predator.common.gameplay.shackle.Shackles.isShackled(mob));

            if (!WAS_ALREADY_NO_AI.remove(mob.getUUID())) {
                mob.setNoAi(false);
            }
        } else {
            letGo(living);
        }

        broadcast(living, false);
    }

    /**
     * Times out players' nets in this level. Iterates a copy of the key set, since {@link #release} mutates the map.
     */
    public static void tickLevel(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        // Before the empty check: NetStruggle must see a player stop being netted to remove its bar.
        for (var player : serverLevel.players()) {
            NetStruggle.tickPlayer(player);
        }

        if (NETTED.isEmpty()) {
            return;
        }

        for (var id : Set.copyOf(NETTED.keySet())) {
            var entity = serverLevel.getEntity(id);

            // Absent from this level means it is in another one; do not forget it here.
            if (entity == null) {
                continue;
            }

            if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
                // Hand the AI back even to a dead mob: a slime copies its own noAi onto the slimes it splits into.
                if (entity instanceof Mob mob && !WAS_ALREADY_NO_AI.contains(id)) {
                    mob.setNoAi(false); // legacy: nets from before this change persisted the flag
                    setGoapEnabled(mob, true);
                }

                // Clients are told too: a player keeps the same entity id when they respawn, and without this their
                // client still thought them netted (clicks swallowed, struggle screen up) until a relog.
                if (entity instanceof LivingEntity dead) {
                    broadcast(dead, false);
                }

                NETTED.remove(id);
                NETTED_LEVEL.remove(id);
                WAS_ALREADY_NO_AI.remove(id);

                continue;
            }

            // Only players are timed out here, since only a player mashes free. Mobs carry their own state and tick
            // themselves (MixinMob_NettedHold).
            if (serverLevel.getGameTime() >= NETTED.get(id)) {
                release(living);
                continue;
            }

            // The hold is a transient modifier, gone when a player logs out; a relog inside the window walked free
            // while still counted as netted. Put back if missing (a no-op otherwise). When it was missing, this is a
            // fresh login: tell the player's own client too (its net state went with the old entity id), or it never
            // sends struggle input and the player stands frozen for the whole window.
            var speed = living.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && speed.getModifier(NET_SPEED_MODIFIER) == null) {
                holdStill(living);
                if (living instanceof ServerPlayer relogged) {
                    Predator.MOD.networking().sendToClient(relogged, new S2CNetStatePayload(relogged.getId(), true));
                }
            }

            if (living instanceof ServerPlayer moved) {
                var previous = NETTED_LEVEL.put(id, serverLevel.dimension());

                if (previous != null && previous != serverLevel.dimension()) {
                    Predator.MOD.networking().sendToClient(moved, new S2CNetStatePayload(moved.getId(), true));
                }
            }
        }
    }

    /**
     * Hands a newly arrived observer the current state, or an already-netted mob would be drawn with no net.
     */
    public static void onStartTracking(Entity tracked, Player observer) {
        if (observer instanceof ServerPlayer player && tracked instanceof LivingEntity living && isNetted(living)) {
            Predator.MOD.networking().sendToClient(player, new S2CNetStatePayload(living.getId(), true));
        }
    }

    /** Sent to everyone who can see the mob, not just the thrower. */
    private static void broadcast(LivingEntity living, boolean netted) {
        if (!(living.level() instanceof ServerLevel level)) {
            return;
        }

        for (var player : level.players()) {
            Predator.MOD.networking().sendToClient(player, new S2CNetStatePayload(living.getId(), netted));
        }
    }

    /**
     * Server stopped: forget everything. These are this world's game times; another world's clock would misread them.
     */
    public static void clear() {
        NET_IMMUNE_UNTIL.clear();
        NETTED.clear();
        NETTED_LEVEL.clear();
        WAS_ALREADY_NO_AI.clear();
    }

    /** Whether this mob had noAi before the net; saved with the mob so a reload never wakes a display mob. */
    public static boolean wasAlreadyNoAi(Mob mob) {
        return WAS_ALREADY_NO_AI.contains(mob.getUUID());
    }

    /** Restores the saved "had noAi before the net" mark on load. */
    public static void markWasAlreadyNoAi(Mob mob) {
        WAS_ALREADY_NO_AI.add(mob.getUUID());
    }
}
