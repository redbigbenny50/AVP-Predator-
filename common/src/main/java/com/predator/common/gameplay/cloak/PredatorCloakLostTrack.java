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
 * target, so each pursuer is instead sent to the wearer's last known position and gives up when it arrives and finds
 * nothing. Move away and it never reaches you; stand still and it walks into you.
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
        BlockPos lastKnown,
        int expiryTick,
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,
        int nextMoveTick
    ) {}

    /** {@code moveTo} is a full path search, so it is re-issued at most once a second, not every tick. */
    private static final int REPATH_INTERVAL_TICKS = 20;

    /**
     * Called when the wearer's field re-engages. Every mob currently targeting them is handed the position they were
     * last seen at and keeps hunting it.
     */
    public static void onConcealed(LivingEntity wearer) {
        if (!(wearer.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        var lastKnown = wearer.blockPosition();
        var expiry = serverLevel.getServer().getTickCount() + MAX_PURSUIT_TICKS;
        var searchBox = new AABB(wearer.blockPosition()).inflate(SEARCH_RADIUS);

        for (var mob : serverLevel.getEntitiesOfClass(Mob.class, searchBox, m -> m.getTarget() == wearer)) {
            PURSUITS.put(mob.getUUID(), new Pursuit(lastKnown, expiry, serverLevel.dimension(), 0));
        }
    }

    /**
     * Per-tick sweep over active pursuits only. A pursuer drops its target on reaching the spot or timing out; if the
     * wearer is visible again, ordinary targeting takes over.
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

            var target = pursuer.getTarget();

            // The wearer became visible again, or the mob moved on by itself: let normal targeting resume.
            if (!(target instanceof LivingEntity wearer) || !PredatorCloak.isConcealed(wearer)) {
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
                pursuer.setTarget(null);
                return true;
            }

            // Keep walking to the remembered spot rather than to the wearer's live position.
            if (now >= pursuit.nextMoveTick()) {
                pursuer.getNavigation()
                    .moveTo(
                        pursuit.lastKnown().getX() + 0.5,
                        pursuit.lastKnown().getY(),
                        pursuit.lastKnown().getZ() + 0.5,
                        1.0
                    );
                entry.setValue(
                    new Pursuit(pursuit.lastKnown(), pursuit.expiryTick(), pursuit.dimension(), now + REPATH_INTERVAL_TICKS)
                );
            }

            return false;
        });
    }
}
