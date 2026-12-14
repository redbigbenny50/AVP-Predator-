package com.predator.common.debug;

import com.blib.api.common.pathfinding.v1.navigator.PathNavigatorApi;
import com.blib.api.common.pathfinding.v1.node.PathPosture;
import com.blib.api.common.pathfinding.v1.path.BLibPath;
import com.blib.api.common.pathfinding.v1.terrain.TerrainType;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import org.joml.Vector3f;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Draws a mob's current BLib path as a particle trail for watching players: "where is it going", where BLib's own
 * debugger answers "why". Read-only use of the public {@link BLibPath} API.
 * <p>
 * Flame = ground node, soul flame = crawled, bubbles = water, end rod = the node it is heading to now, green = the
 * destination. Purple sparks mark a climbing yautja.
 */
public final class PredatorPathDebug {

    /** Concurrent so a command changing it mid-iteration can never throw into the tick loop. */
    private static final Set<UUID> WATCHERS = ConcurrentHashMap.newKeySet();

    /** Redraw interval in ticks; every tick would flood the packet stream. */
    private static final int DRAW_INTERVAL_TICKS = 5;

    /** Blocks. A watcher further away than this from the mob sees nothing, so a busy world stays cheap. */
    private static final double WATCH_RADIUS = 96.0;

    /** Cap on nodes drawn per path, so a 400-node route cannot spike the packet count. */
    private static final int MAX_NODES_DRAWN = 128;

    /** Climb marker colour. Not used by any node type, so it can never be read as part of the route. */
    private static final Vector3f CLIMB_PURPLE = new Vector3f(0.72F, 0.28F, 0.94F);

    private PredatorPathDebug() {
        throw new UnsupportedOperationException();
    }

    public static boolean toggle(ServerPlayer player, boolean enabled) {
        return enabled ? WATCHERS.add(player.getUUID()) : WATCHERS.remove(player.getUUID());
    }

    /** Switches everyone off (server stop), so the next world in this session starts quiet. */
    public static void clear() {
        WATCHERS.clear();
    }

    public static boolean isWatching(ServerPlayer player) {
        return WATCHERS.contains(player.getUUID());
    }

    public static int watcherCount() {
        return WATCHERS.size();
    }

    /**
     * Called from a BLib-navigated mob's server tick. With nobody watching it costs one empty-set check per mob per
     * tick.
     */
    public static void draw(Mob mob, PathNavigatorApi navigator) {
        if (WATCHERS.isEmpty() || mob.tickCount % DRAW_INTERVAL_TICKS != 0) {
            return;
        }

        if (!(mob.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        // Climbing is not part of the path (YautjaClimb drives velocity outside the planner), so mark the climber.
        drawClimbMarker(serverLevel, mob);

        var path = navigator.getState().getCurrentPath();

        if (path == null || path.getNodeCount() == 0) {
            return;
        }

        for (var player : serverLevel.players()) {
            if (!WATCHERS.contains(player.getUUID())) {
                continue;
            }

            if (player.distanceToSqr(mob) > WATCH_RADIUS * WATCH_RADIUS) {
                continue;
            }

            drawFor(serverLevel, player, path);
        }
    }

    /** Purple sparks on a climbing yautja, a colour no path node uses. */
    private static void drawClimbMarker(ServerLevel level, Mob mob) {
        if (!(mob instanceof Yautja yautja) || !yautja.isClimbing()) {
            return;
        }

        for (var player : level.players()) {
            if (!WATCHERS.contains(player.getUUID()) || player.distanceToSqr(mob) > WATCH_RADIUS * WATCH_RADIUS) {
                continue;
            }

            level.sendParticles(
                player,
                new DustParticleOptions(CLIMB_PURPLE, 0.6F),
                true,
                mob.getX(),
                mob.getY() + mob.getBbHeight() * 0.5,
                mob.getZ(),
                2,
                0.2,
                0.3,
                0.2,
                0.0
            );
        }
    }

    private static void drawFor(ServerLevel level, ServerPlayer player, BLibPath path) {
        var count = Math.min(path.getNodeCount(), MAX_NODES_DRAWN);
        var current = path.getCurrentNodeIndex();
        var last = path.getNodeCount() - 1;

        for (var index = 0; index < count; index++) {
            var node = path.getNode(index);

            level.sendParticles(
                player,
                particleFor(node.getTerrainType(), node.getPosture(), index == current, index == last),
                true,
                node.getX() + 0.5,
                node.getY() + 0.5,
                node.getZ() + 0.5,
                1,
                0.0,
                0.0,
                0.0,
                0.0
            );
        }
    }

    /** The destination and "heading here" markers win over posture and terrain. */
    private static ParticleOptions particleFor(
        TerrainType terrain,
        PathPosture posture,
        boolean isCurrent,
        boolean isLast
    ) {
        if (isLast) {
            return ParticleTypes.HAPPY_VILLAGER;
        }

        if (isCurrent) {
            return ParticleTypes.END_ROD;
        }

        if (posture == PathPosture.CRAWLING) {
            return ParticleTypes.SOUL_FIRE_FLAME;
        }

        return terrain == TerrainType.WATER ? ParticleTypes.BUBBLE : ParticleTypes.FLAME;
    }
}
