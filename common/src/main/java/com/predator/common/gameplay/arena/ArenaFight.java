package com.predator.common.gameplay.arena;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One running fight, in memory only: a restart ends every fight. Fighters' gear is safe in {@link ArenaStorage}, and
 * {@link ArenaFights#onServerStarted} unlocks the arenas.
 */
final class ArenaFight {

    final Arena arena;

    /** The dimension it runs in: only that dimension's tick touches it. */
    final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;

    final BlockPos center;

    /** The mobs this fight draws from, weakest first (one for a single pick, the mod's list for MIXED). */
    final List<EntityType<?>> pool;

    final boolean mixed;

    /** 0 = endless. */
    final int rounds;

    /** In halves: 2 = x1, 3 = x1.5, 4 = x2, 6 = x3. */
    final int multiplier;

    final ArenaLoadout loadout;

    final Set<UUID> fighters = new LinkedHashSet<>();

    /** Rounds each fighter has seen completed (honor pays only from the 3rd). */
    final Map<UUID, Integer> roundsDone = new HashMap<>();

    /** Honor earned so far, per fighter, in halves (a gold offering pays one and a half per round). */
    final Map<UUID, Integer> earned = new HashMap<>();

    /** Where each fighter last stood inside the border, to put them back after a knock. */
    final Map<UUID, Vec3> lastInside = new HashMap<>();

    final Set<UUID> mobs = new LinkedHashSet<>();

    /** Anyone seen in creative at any point in this fight; they get no reward. */
    final Set<UUID> creative = new java.util.HashSet<>();

    /** When each fighter was last put back from outside the border (the 5-second grace). */
    final Map<UUID, Long> borderWarnedAt = new HashMap<>();

    /**
     * Who was already inside when the fight began (fighters' pets and mounts): they may stay; anything else is pushed
     * out.
     */
    final Set<UUID> allowed = new java.util.HashSet<>();

    /** The engine's own reward drops: the only arena-only items allowed to lie on the ground. */
    final Set<UUID> rewardDrops = new java.util.HashSet<>();

    int round;

    int toSpawn;

    long roundStarted;

    /** When the next round begins (the countdown before round 1, the rest between rounds); 0 while a round runs. */
    long nextRoundAt;

    /** This round's kind. */
    ArenaRoundKind kind = ArenaRoundKind.DEFAULT;

    /** The special round's one mob type, or the champion's. */
    net.minecraft.world.entity.EntityType<?> roundType;

    @org.jetbrains.annotations.Nullable
    java.util.UUID champion;

    int tick;

    /** Spawn attempts in a row that found no spot. */
    int failedSpawns;

    /** Spawns in a row another mod refused (addFreshEntity false). */
    int refusedSpawns;

    /** Mobs that actually joined the world this round: a round where none did was never fought and pays nothing. */
    int spawned;

    final net.minecraft.server.level.ServerBossEvent bar = new net.minecraft.server.level.ServerBossEvent(
        net.minecraft.network.chat.Component.empty(),
        net.minecraft.world.BossEvent.BossBarColor.YELLOW,
        net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS
    );

    /** How many mobs this round began with (for the bar). */
    int roundSize;

    ArenaFight(
        Arena arena,
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,
        BlockPos center,
        List<EntityType<?>> pool,
        boolean mixed,
        int rounds,
        int multiplier,
        ArenaLoadout loadout
    ) {
        this.arena = arena;
        this.dimension = dimension;
        this.center = center;
        this.pool = new ArrayList<>(pool);
        this.mixed = mixed;
        this.rounds = rounds;
        this.multiplier = multiplier;
        this.loadout = loadout;
    }

    /** Enemy strength this round: the offering's multiplier, then ten percent more every round, with no cap. */
    double strength() {
        return (multiplier / 2.0D) * (1.0D + 0.10D * (round - 1));
    }
}
