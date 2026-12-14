package com.predator.common.gameplay.cloak;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mobs already hunting the wearer when the cloak comes back up. {@code getVisibilityPercent} only gates acquiring a
 * target, and a mob that keeps its target keeps chasing the live position (its attack goal re-paths to it whenever it
 * has line of sight). So each pursuer drops the target at once and is walked to the wearer's last known position,
 * giving up when it arrives or times out. Move away and it never reaches you; stand still (within 2 blocks the cloak no
 * longer hides you from targeting) and it finds you again. Cloak-immune mobs keep their target.
 */
public final class PredatorCloakLostTrack {

    /** How close a pursuer must get to the remembered spot before it accepts the wearer is not there. */
    private static final double ARRIVAL_DISTANCE_SQ = 4.0;

    /** How long a pursuer keeps hunting a remembered spot before giving up regardless: 160 ticks (8 s). */
    private static final int MAX_PURSUIT_TICKS = 160;

    /** How far out to look for mobs already locked onto the wearer. */
    private static final double SEARCH_RADIUS = 48.0;

    private static final Map<UUID, Pursuit> PURSUITS = new HashMap<>();

    /** Forgets every pursuit when the server stops. */
    public static void clear() {
        PURSUITS.clear();
    }

    private PredatorCloakLostTrack() {
        throw new UnsupportedOperationException();
    }

    private record Pursuit(
        UUID wearer,
        BlockPos lastKnown,
        int expiryTick,
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,
        int nextMoveTick
    ) {}

    /** {@code moveTo} is a full path search, so it is re-issued at most once a second, not every tick. */
    private static final int REPATH_INTERVAL_TICKS = 20;

    /**
     * If something else stopped the walk (the attack goal stopping on the dropped target, a stroll), it is re-issued
     * after this many ticks instead of waiting out the full interval.
     */
    private static final int STOPPED_REPATH_TICKS = 5;

    /**
     * Called when the wearer's field re-engages. Every mob currently targeting them (bar cloak-immune ones) loses the
     * target and is sent to the position the wearer was last seen at instead.
     */
    public static void onConcealed(LivingEntity wearer) {
        if (!(wearer.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        var lastKnown = wearer.blockPosition();
        var expiry = serverLevel.getServer().getTickCount() + MAX_PURSUIT_TICKS;
        var searchBox = new AABB(wearer.blockPosition()).inflate(SEARCH_RADIUS);

        for (
            var mob : serverLevel.getEntitiesOfClass(
                Mob.class,
                searchBox,
                m -> m.getTarget() == wearer && !PredatorCloak.isImmune(m)
            )
        ) {
            // Brain-driven mobs (piglins, hoglins) read their target from memory, not the goal field.
            mob.setTarget(null);
            mob.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET);
            PURSUITS.put(mob.getUUID(), new Pursuit(wearer.getUUID(), lastKnown, expiry, serverLevel.dimension(), 0));
        }
    }

    /**
     * Per-tick sweep over active pursuits only. A pursuer gives up on reaching the spot or timing out. If it picks up a
     * target of its own (it was hit, or it found the wearer close up) the pursuit ends; if the wearer is visible again
     * it gets the wearer back as its target.
     */
    public static void tick(ServerLevel level) {
        if (PURSUITS.isEmpty()) {
            return;
        }

        var now = level.getServer().getTickCount();

        var dimension = level.dimension();

        PURSUITS.entrySet().removeIf(entry -> {
            var pursuit = entry.getValue();

            // Runs once per dimension and the lookup only finds mobs in this one, so skip other dimensions' pursuits.
            if (!pursuit.dimension().equals(dimension)) {
                return false;
            }

            var mob = level.getEntity(entry.getKey());

            if (!(mob instanceof Mob pursuer) || pursuer.isRemoved()) {
                return true;
            }

            // It took a target by itself (hit by someone, or the wearer came within reach): ordinary targeting rules.
            if (pursuer.getTarget() != null) {
                return true;
            }

            // The wearer logged out, died or left this dimension: nothing left to look for.
            if (!(level.getEntity(pursuit.wearer()) instanceof LivingEntity wearer) || !wearer.isAlive()) {
                return true;
            }

            // The field dropped (or water shorts it): the wearer is plain to see again, so the hunt goes on.
            if (!PredatorCloak.isConcealed(wearer)) {
                if (pursuer.distanceToSqr(wearer) <= SEARCH_RADIUS * SEARCH_RADIUS && pursuer.canAttack(wearer)) {
                    pursuer.setTarget(wearer);
                }

                return true;
            }

            if (
                now >= pursuit.expiryTick()
                    || pursuer.distanceToSqr(
                        pursuit.lastKnown().getX() + 0.5,
                        pursuit.lastKnown().getY(),
                        pursuit.lastKnown().getZ() + 0.5
                    ) <= ARRIVAL_DISTANCE_SQ
            ) {
                pursuer.getNavigation().stop();
                return true;
            }

            // Keep walking to the remembered spot rather than to the wearer's live position.
            if (
                now >= pursuit.nextMoveTick()
                    || (pursuer.getNavigation().isDone() && now >= pursuit.nextMoveTick() - REPATH_INTERVAL_TICKS + STOPPED_REPATH_TICKS)
            ) {
                pursuer.getNavigation()
                    .moveTo(
                        pursuit.lastKnown().getX() + 0.5,
                        pursuit.lastKnown().getY(),
                        pursuit.lastKnown().getZ() + 0.5,
                        1.0
                    );
                entry.setValue(
                    new Pursuit(
                        pursuit.wearer(),
                        pursuit.lastKnown(),
                        pursuit.expiryTick(),
                        pursuit.dimension(),
                        now + REPATH_INTERVAL_TICKS
                    )
                );
            }

            return false;
        });
    }
}
