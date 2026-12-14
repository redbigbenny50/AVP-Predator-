package com.predator.common.gameplay.entity.living.yautja;

import com.predator.common.registry.init.PredatorMobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * "Am I losing this?": being outnumbered and bleeding fast, the readings the fall-back goal and the adrenaline rush
 * share. While outnumbered, a yautja retargets the weakest enemy to clear adds first.
 */
public final class YautjaThreatAssessment {

    /** How many hostiles within {@link #CROWD_RADIUS} count as outnumbered. */
    public static int CROWD_COUNT = 3;

    public static double CROWD_RADIUS = 12.0D;

    /** Fraction of max health that must be lost inside {@link #BURST_WINDOW_TICKS} to count as bleeding fast. */
    public static float BURST_FRACTION = 0.25F;

    public static int BURST_WINDOW_TICKS = 60;

    /** The rush's duration, and how long before it can be granted again. */
    public static int RUSH_DURATION_TICKS = 20 * 60;

    public static int RUSH_COOLDOWN_TICKS = 20 * 90;

    private YautjaThreatAssessment() {
        throw new UnsupportedOperationException();
    }

    /**
     * Each yautja's crowd, cached for the rest of the game tick since several goals ask for it each tick and each scan
     * is an entity query plus line-of-sight rays. Emptied whenever the game time moves on, so it only ever holds this
     * tick's entries, and on server stop, so a quit world is not kept in memory (each crowd holds its mobs, and through
     * them their level).
     */
    private static final java.util.Map<Yautja, List<LivingEntity>> CROWD_THIS_TICK = new java.util.HashMap<>();

    /** The game time the entries in {@link #CROWD_THIS_TICK} belong to. */
    private static long crowdGameTime = Long.MIN_VALUE;

    /** Drops every cached crowd. Called on server stop. */
    public static void clear() {
        CROWD_THIS_TICK.clear();
        crowdGameTime = Long.MIN_VALUE;
    }

    /** {@return everything within CROWD_RADIUS that is in this fight, unmodifiable} */
    public static List<LivingEntity> crowd(Yautja yautja) {
        // Server thread only: the cache map is not thread-safe, and the client never needs the crowd.
        if (yautja.level().isClientSide) {
            return scanCrowd(yautja);
        }

        var gameTime = yautja.level().getGameTime();
        if (gameTime != crowdGameTime) {
            CROWD_THIS_TICK.clear();
            crowdGameTime = gameTime;
        }

        var cached = CROWD_THIS_TICK.get(yautja);
        if (cached != null) {
            return cached;
        }

        var fresh = java.util.List.copyOf(scanCrowd(yautja));
        CROWD_THIS_TICK.put(yautja, fresh);

        return fresh;
    }

    private static List<LivingEntity> scanCrowd(Yautja yautja) {
        return yautja.level()
            .getEntitiesOfClass(
                LivingEntity.class,
                yautja.getBoundingBox().inflate(CROWD_RADIUS),
                candidate -> candidate != yautja
                    && candidate.isAlive()
                    && !candidate.isSpectator()
                    && !(candidate instanceof Player player && (player.isCreative() || player.isSpectator()))
                    && !(candidate instanceof Yautja)
                    && isFightingIt(yautja, candidate)
                    && yautja.hasLineOfSight(candidate)
            );
    }

    /**
     * {@return whether {@code candidate} is actually in this fight} Its own target, something targeting it, or
     * something that hit it in the last {@link Yautja#RECENT_ATTACKER_TICKS} ticks. Bystanders such as grazing sheep
     * must not count toward being outnumbered.
     */
    public static boolean isFightingIt(Yautja yautja, LivingEntity candidate) {
        if (candidate == yautja.getTarget()) {
            return true;
        }

        if (candidate instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == yautja) {
            return true;
        }

        return yautja.wasRecentlyAttackedBy(candidate);
    }

    public static boolean isOutnumbered(Yautja yautja) {
        return crowd(yautja).size() >= CROWD_COUNT;
    }

    /** {@return whether it has lost BURST_FRACTION of its max health inside the window} */
    public static boolean isBleedingFast(Yautja yautja) {
        return yautja.getRecentDamage() >= yautja.getMaxHealth() * BURST_FRACTION;
    }

    /**
     * {@return the weakest thing in the crowd, or null} Lowest current health, not max: an almost-dead brute is the
     * faster kill, and the point is to thin the crowd.
     */
    public static @Nullable LivingEntity weakest(List<LivingEntity> crowd) {
        LivingEntity weakest = null;

        for (var candidate : crowd) {
            if (weakest == null || candidate.getHealth() < weakest.getHealth()) {
                weakest = candidate;
            }
        }

        return weakest;
    }

    /** Grants the rush if it is outnumbered and off cooldown. Server side. */
    public static void tickRush(Yautja yautja) {
        // The crowd count is a box search, so it runs every 5th tick and only for a yautja that is fighting: with a
        // target, or hit in the last 5 seconds.
        if ((yautja.tickCount + yautja.getId()) % 5 != 0 || yautja.getTarget() == null && yautja.getLastHurtByMob() == null) {
            return;
        }

        if (yautja.tickCount < yautja.getNextAdrenalineTick() || !isOutnumbered(yautja)) {
            return;
        }

        yautja.addEffect(new MobEffectInstance(PredatorMobEffects.getAdrenalineRushHolder(), RUSH_DURATION_TICKS, 0, false, true, true));
        yautja.setAdrenalineCooldown(RUSH_DURATION_TICKS + RUSH_COOLDOWN_TICKS);
    }
}
