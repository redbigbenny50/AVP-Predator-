package com.predator.common.gameplay.arena;

import com.predator.common.config.YautjaHonorConfig;
import com.predator.common.gameplay.hunt.HonorLedger;
import com.predator.common.registry.tag.PredatorItemTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Starts and runs arena fights, modelled on MobArena: countdown, rounds that end when every mob is dead, rests, an
 * alive cap, special and champion rounds. Honor per round: 3, +5 special, +20 champion, times the offering; doubled for
 * finishing a set fight. Per fight, fighters are checked every 10 ticks, mobs counted every 20, and one mob spawns at
 * most every 10.
 */
public final class ArenaFights {

    /** Everything the altar screen chose. {@code rounds} 0 is ENDLESS; {@code multiplier} is in halves (2 = x1). */
    public record Request(
        BlockPos center,
        ArenaOpponents.Group group,
        ArenaOpponents.Option option,
        int rounds,
        int loadout,
        int multiplier
    ) {}

    /** The tag every arena mob carries, read by this mod and (as a plain string) by avp_alien and avp_human. */
    public static final String MOB_TAG = "avp_arena";

    private static final ResourceLocation BOOST = ResourceLocation.fromNamespaceAndPath("avp_predator", "arena_strength");

    private static final int MAX_ALIVE = 12;

    /** Honor per completed round, before the offering's multiplier. */
    private static final int HONOR_PER_ROUND = 3;

    /** A fighter out before completing this many rounds earns no honor. */
    public static final int MIN_ROUNDS_FOR_HONOR = 3;

    private static final int COUNTDOWN = 100;

    private static final int REST = 100;

    private static final long ROUND_TIMEOUT = 6000L;

    private static final double MIN_SPAWN_DISTANCE = 5.0D;

    /** Out of the border a second time within this many ticks: the fight ends. */
    private static final long BORDER_GRACE = 100L;

    private static final Map<UUID, ArenaFight> FIGHTS = new HashMap<>();

    /**
     * How long an arena stays locked after its fight ends. Leftover acid lives at most about 46 seconds (a full-size
     * pool shrinking step by step), so one minute covers it, along with fire and fuses still burning.
     */
    public static final long SETTLE_TICKS = 20L * 60L;

    /**
     * Per dimension, the game time until which some arena there is still settling. Expired entries are dropped by
     * {@link ArenaManager#locked}.
     */
    private static final Map<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>, Long> SETTLING =
        new HashMap<>();

    private ArenaFights() {}

    /** Whether any fight is running anywhere: the hot hooks (every block break) return at once when not. */
    public static boolean anyFight() {
        return !FIGHTS.isEmpty() || !SETTLING.isEmpty();
    }

    /** Drops this dimension's settle entry once its window has passed. */
    static void expireSettling(net.minecraft.world.level.Level level) {
        var until = SETTLING.get(level.dimension());

        if (until != null && level.getGameTime() >= until) {
            SETTLING.remove(level.dimension());
        }
    }

    public static boolean isArenaMob(net.minecraft.world.entity.Entity entity) {
        return entity.getTags().contains(MOB_TAG);
    }

    // ------------------------------------------------------------------------------------------------ starting

    /** {@return whether the fight began} (the altar screen then uses up the offering and closes) */
    public static boolean start(ServerPlayer starter, Request request) {
        var level = starter.serverLevel();
        var manager = ArenaManager.get(level);
        var altar = level.getBlockEntity(request.center()) instanceof ArenaAltarBlockEntity a ? a : null;
        var arena = manager == null || altar == null ? null : manager.byId(altar.arena());

        if (arena == null) {
            return false;
        }

        if (arena.fighting()) {
            return refuse(starter, "fighting");
        }

        if (request.multiplier() <= 0) {
            return refuse(starter, "no_offering");
        }

        var saved = altar.loadout(request.loadout());

        if (saved == null) {
            return refuse(starter, "no_loadout");
        }

        // A copy: the owner editing that loadout mid-fight (an editor left open) must not change this fight's gear.
        var loadout = ArenaLoadout.load(saved.save(level.registryAccess()), level.registryAccess());

        // No fights in Peaceful: hostile mobs vanish at once, so every round would complete for free.
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            return refuse(starter, "peaceful");
        }

        if (!request.option().available()) {
            return refuse(starter, "unavailable");
        }

        var pool = request.option().type() != null
            ? List.<EntityType<?>>of(request.option().type())
            : ArenaOpponents.mixed(request.group());

        if (pool.isEmpty()) {
            return refuse(starter, "unavailable");
        }

        // Every player inside the border when it starts joins.
        var fighters = new ArrayList<ServerPlayer>();

        for (var player : level.players()) {
            if (
                player.isAlive() && !player.isSpectator() && !ArenaFightState.isFighting(player) && arena.contains(
                    player.getX(),
                    player.getZ()
                )
            ) {
                fighters.add(player);
            }
        }

        if (fighters.isEmpty()) {
            return refuse(starter, "nobody_inside");
        }

        var fight = new ArenaFight(
            arena,
            level.dimension(),
            request.center(),
            pool,
            request.option().type() == null,
            request.rounds(),
            request.multiplier(),
            loadout
        );
        var storage = ArenaStorage.get(level.getServer());

        for (var player : fighters) {
            // Another fighter's open screen (an altar with its own offering in it, a crafting table, an anvil) is
            // closed first so its items go back into the inventory and are stored with the rest. Closed later, they
            // would land in the arena inventory and be wiped when the fight ends. The starter's altar spends its
            // offering itself; the loadout and reward editors hold no real items.
            if (
                player != starter && !(player.containerMenu == player.inventoryMenu
                    || player.containerMenu instanceof com.predator.common.gameplay.arena.menu.ArenaLoadoutMenu
                    || player.containerMenu instanceof com.predator.common.gameplay.arena.menu.ArenaRewardsMenu)
            ) {
                player.closeContainer();
            }

            storage.store(player);
            equip(player, loadout);
            fight.fighters.add(player.getUUID());
            fight.lastInside.put(player.getUUID(), player.position());

            if (player.isCreative()) {
                fight.creative.add(player.getUUID());
            }

            ArenaFightState.add(player.getUUID());
            fight.bar.addPlayer(player);
        }

        for (var entity : level.getEntitiesOfClass(LivingEntity.class, fightBox(arena), e -> arena.contains(e.getX(), e.getZ()))) {
            fight.allowed.add(entity.getUUID());
        }

        arena.setFighting(true);
        manager.changed();
        fight.nextRoundAt = level.getGameTime() + COUNTDOWN;
        fight.bar.setName(Component.translatable("message.avp_predator.arena.countdown", COUNTDOWN / 20));
        fight.bar.setProgress(1.0F);
        FIGHTS.put(arena.id(), fight);
        tellAll(level, fight, "begins", ChatFormatting.GOLD, fighters.size());
        return true;
    }

    private static boolean refuse(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.avp_predator.arena." + key).withStyle(ChatFormatting.RED), true);
        return false;
    }

    /**
     * The loadout's arena-only copies, into the slots it names (inventory slots: 0-8 hotbar, 9-35 pack, 36-39 armour,
     * 40 offhand).
     */
    private static void equip(ServerPlayer player, ArenaLoadout loadout) {
        var inventory = player.getInventory();
        var slots = loadout.slots();
        // Loadout armour runs head to feet; the inventory's runs feet (36) to head (39).
        inventory.setItem(39, ArenaItems.arenaCopy(slots.get(ArenaLoadout.ARMOR)));
        inventory.setItem(38, ArenaItems.arenaCopy(slots.get(ArenaLoadout.ARMOR + 1)));
        inventory.setItem(37, ArenaItems.arenaCopy(slots.get(ArenaLoadout.ARMOR + 2)));
        inventory.setItem(36, ArenaItems.arenaCopy(slots.get(ArenaLoadout.ARMOR + 3)));
        inventory.setItem(40, ArenaItems.arenaCopy(slots.get(ArenaLoadout.OFFHAND)));

        for (int i = 0; i < 9; i++) {
            inventory.setItem(i, ArenaItems.arenaCopy(slots.get(ArenaLoadout.HOTBAR + i)));
        }

        for (int i = 0; i < 18; i++) {
            inventory.setItem(9 + i, ArenaItems.arenaCopy(slots.get(ArenaLoadout.PACK + i)));
        }

        player.inventoryMenu.broadcastChanges();
    }

    // ------------------------------------------------------------------------------------------------ ticking

    public static void tickLevel(Level level) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }

        // Gear left in storage by a disconnect, a crash or a death that slipped past the rescue comes back here.
        if (server.dimension() == Level.OVERWORLD && server.getGameTime() % 100L == 0L) {
            restoreStranded(server.getServer());
        } else if (server.dimension() == Level.OVERWORLD) {
            // A player who just logged in (a fresh entity, so a low tick count) is dealt with at once: a fighter who
            // logged out mid-fight came back holding the arena copies, outside every fight guard, and had up to five
            // seconds to put them in a chest.
            ArenaStorage storage = null;
            for (var player : server.getServer().getPlayerList().getPlayers()) {
                if (player.tickCount < 20) {
                    if (storage == null) {
                        storage = ArenaStorage.get(server.getServer());
                    }
                    restoreOne(storage, player);
                }
            }
        }

        if (FIGHTS.isEmpty()) {
            return;
        }

        for (var fight : new ArrayList<>(FIGHTS.values())) {
            if (fight.dimension == server.dimension()) {
                tick(server, fight);
            }
        }
    }

    private static void tick(ServerLevel level, ArenaFight fight) {
        fight.tick++;
        var now = level.getGameTime();

        // Switched to Peaceful mid-fight: its mobs vanish without a kill, so the fight stops here (no round is paid).
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            end(level, fight, "peaceful");
            return;
        }

        if (fight.tick % 10 == 0) {
            if (!checkFighters(level, fight)) {
                return;
            }

            keepOutsidersOut(level, fight);
        }

        if (fight.fighters.isEmpty()) {
            end(level, fight, "all_out");
            return;
        }

        if (fight.nextRoundAt > 0) {
            var left = (int) Math.max(0, (fight.nextRoundAt - now + 19) / 20);
            fight.bar.setName(
                Component.translatable(fight.round == 0 ? "message.avp_predator.arena.countdown" : "message.avp_predator.arena.rest", left)
            );

            if (now >= fight.nextRoundAt) {
                beginRound(level, fight, now);
            }

            return;
        }

        if (fight.tick % 20 == 0) {
            pruneMobs(level, fight);
            keepMobsInside(level, fight);
            updateBar(level, fight);
        }

        if (fight.toSpawn > 0 && fight.tick % 10 == 0 && fight.mobs.size() < MAX_ALIVE) {
            // Another mod's mob can throw while it sets itself up; never let that take the server tick down.
            var before = fight.toSpawn;

            try {
                spawnOne(level, fight);
            } catch (RuntimeException exception) {
                com.predator.Predator.LOGGER.warn("Arena: could not spawn a {}, skipping it", fight.roundType, exception);

                // Only when spawnOne had not already counted it (a throw after it joined): counted twice, toSpawn went
                // below zero and the round could never complete.
                if (fight.toSpawn == before) {
                    fight.toSpawn--;
                }

                fight.refusedSpawns = 0;
            }
        }

        if (fight.toSpawn == 0 && fight.mobs.isEmpty() && fight.tick % 20 == 0) {
            // Every mob given up on (no room, refused by another mod): nothing was fought, so the round is not paid and
            // the fight stops rather than hand out free honor each round.
            if (fight.spawned == 0) {
                end(level, fight, "no_room");
                return;
            }

            completeRound(level, fight, now);
            return;
        }

        if (now - fight.roundStarted > ROUND_TIMEOUT) {
            end(level, fight, "timed_out");
        }
    }

    /**
     * Every fighter must be online, alive and inside the border. One who steps out is put back once with a warning; out
     * again within the grace, the fight is cancelled. {@return false when the fight was ended}
     */
    private static boolean checkFighters(ServerLevel level, ArenaFight fight) {
        for (var id : new ArrayList<>(fight.fighters)) {
            var player = level.getServer().getPlayerList().getPlayer(id);

            if (player == null || player.serverLevel() != level) {
                // Logged out (or gone to another dimension) holding arena gear: wiped when next seen, before their own
                // gear comes back.
                ArenaStorage.get(level.getServer()).markWipe(id);
                end(level, fight, "left");
                return false;
            }

            // Died outright (the void, /kill): out of the fight. Gear is not restored into the dead body; the 5-second
            // sweep hands it back once they respawn.
            if (!player.isAlive()) {
                fight.fighters.remove(id);
                release(player, fight, false, false);
                continue;
            }

            // Seen in creative even once: no honor from this fight (switching back before the end does not undo it).
            if (player.isCreative()) {
                fight.creative.add(id);
            }

            if (fight.arena.contains(player.getX(), player.getZ())) {
                fight.lastInside.put(id, player.position());
                topUpAmmo(player, fight);
                continue;
            }

            // Out (knocked, hooked, shoved or a misstep): put back once with a warning; out again within 5 seconds ends
            // the fight. Ending on the first exit would let anyone with a fishing rod cancel it.
            var back = fight.lastInside.get(id);
            var now = level.getGameTime();
            // "Never warned" is a missing entry, not Long.MIN_VALUE: now - Long.MIN_VALUE overflows negative and would
            // end the fight on the first step out.
            var warned = fight.borderWarnedAt.get(id);
            var graceSpent = warned != null && now - warned <= BORDER_GRACE;

            if (back != null && (player.hurtTime > 0 || !graceSpent)) {
                player.teleportTo(back.x, back.y, back.z);
                player.setDeltaMovement(Vec3.ZERO);
                player.hurtMarked = true;

                if (player.hurtTime == 0) {
                    fight.borderWarnedAt.put(id, now);
                    player.displayClientMessage(
                        Component.translatable("message.avp_predator.arena.border_warning").withStyle(ChatFormatting.RED),
                        true
                    );
                }

                continue;
            }

            end(level, fight, "left");
            return false;
        }

        return true;
    }

    private static void beginRound(ServerLevel level, ArenaFight fight, long now) {
        fight.round++;
        fight.nextRoundAt = 0;
        fight.roundStarted = now;
        fight.kind = ArenaRoundKind.of(fight.round);
        fight.champion = null;
        fight.spawned = 0;
        fight.failedSpawns = 0;
        fight.refusedSpawns = 0;
        var unlocked = unlocked(fight);
        var fighters = fight.fighters.size();

        switch (fight.kind) {
            case CHAMPION -> {
                fight.roundType = unlocked.get(unlocked.size() - 1);
                fight.toSpawn = 1;
            }
            case SPECIAL -> {
                fight.roundType = unlocked.get(level.random.nextInt(unlocked.size()));
                fight.toSpawn = 8 + 2 * fighters;
            }
            default -> {
                fight.roundType = null;
                fight.toSpawn = fight.round + fighters;
            }
        }

        fight.roundSize = fight.toSpawn;
        fight.bar.setColor(
            fight.kind == ArenaRoundKind.CHAMPION
                ? BossEvent.BossBarColor.RED
                : fight.kind == ArenaRoundKind.SPECIAL ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.YELLOW
        );
        fight.bar.setName(roundName(fight));
        fight.bar.setProgress(1.0F);
        tellAll(level, fight, "round_" + fight.kind.name().toLowerCase(java.util.Locale.ROOT), ChatFormatting.GOLD, fight.round);
    }

    private static Component roundName(ArenaFight fight) {
        return fight.rounds > 0
            ? Component.translatable("message.avp_predator.arena.round_of", fight.round, fight.rounds)
            : Component.translatable("message.avp_predator.arena.round", fight.round);
    }

    /**
     * MIXED climbs: round 1 has the weakest mob, each round unlocks the next one up. A single pick is always itself.
     */
    private static List<EntityType<?>> unlocked(ArenaFight fight) {
        if (!fight.mixed) {
            return fight.pool;
        }

        return fight.pool.subList(0, Math.min(fight.pool.size(), Math.max(1, fight.round)));
    }

    private static void spawnOne(ServerLevel level, ArenaFight fight) {
        var unlocked = unlocked(fight);
        EntityType<?> type = fight.roundType != null ? fight.roundType : unlocked.get(level.random.nextInt(unlocked.size()));
        var at = spawnPoint(level, fight, type);

        if (at == null) {
            // No spot fits it: give up on this one after 20 tries rather than leave the round waiting for the timeout.
            if (++fight.failedSpawns >= 20) {
                fight.failedSpawns = 0;
                fight.toSpawn--;
            }

            return;
        }

        fight.failedSpawns = 0;

        var entity = type.create(level);

        if (!(entity instanceof Mob mob)) {
            if (entity != null) {
                entity.discard();
            }

            // Not a mob after all (nothing to fight): given up on so the round can still end (not counted as spawned).
            fight.toSpawn--;
            return;
        }

        mob.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360.0F, 0.0F);
        // Tagged before its spawn setup: avp_alien's setup would otherwise join it to a hive whose claim it stands in.
        mob.addTag(MOB_TAG);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null);
        mob.setPersistenceRequired();

        for (var slot : EquipmentSlot.values()) {
            mob.setDropChance(slot, 0.0F);
        }

        strengthen(mob, fight);

        // Registered before it joins: the entity-load hook removes any arena mob no fight claims, on this very join.
        fight.mobs.add(mob.getUUID());

        if (!level.addFreshEntity(mob)) {
            fight.mobs.remove(mob.getUUID());

            // Another mod refused it (spawn control, a join listener): give up on it after a few tries rather than
            // retry every 10 ticks until the round times out.
            if (++fight.refusedSpawns >= 3) {
                fight.refusedSpawns = 0;
                fight.toSpawn--;
            }

            return;
        }

        fight.refusedSpawns = 0;
        fight.spawned++;
        fight.toSpawn--;

        if (fight.kind == ArenaRoundKind.CHAMPION) {
            fight.champion = mob.getUUID();
            mob.setCustomName(
                Component.translatable("message.avp_predator.arena.champion", type.getDescription()).withStyle(ChatFormatting.RED)
            );
            mob.setCustomNameVisible(true);
        }

        target(level, fight, mob);
    }

    /**
     * Enemy strength: the offering's multiplier, ten percent more every round with no cap, on health, damage and
     * armour. The champion's health is MobArena's "medium" boss health, (fighters + 1) x 300, times the same strength.
     */
    private static void strengthen(Mob mob, ArenaFight fight) {
        var strength = fight.strength();
        boost(mob, Attributes.ATTACK_DAMAGE, strength);
        boost(mob, Attributes.ARMOR, strength);

        if (fight.kind == ArenaRoundKind.CHAMPION) {
            var health = mob.getAttribute(Attributes.MAX_HEALTH);

            if (health != null) {
                var wanted = (fight.fighters.size() + 1) * 300.0D * strength;
                health.addOrUpdateTransientModifier(
                    new AttributeModifier(
                        BOOST,
                        wanted / Math.max(1.0D, health.getBaseValue()) - 1.0D,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    )
                );
            }
        } else {
            boost(mob, Attributes.MAX_HEALTH, strength);
        }

        mob.setHealth(mob.getMaxHealth());
    }

    private static void boost(
        Mob mob,
        net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
        double strength
    ) {
        var instance = mob.getAttribute(attribute);

        if (instance != null && strength != 1.0D) {
            instance.addOrUpdateTransientModifier(
                new AttributeModifier(BOOST, strength - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            );
        }
    }

    /**
     * A standing spot inside the border that fits the mob, at least 5 blocks from every fighter, near the altar's floor
     * height. Falls back to any fitting spot.
     */
    private static @Nullable Vec3 spawnPoint(ServerLevel level, ArenaFight fight, EntityType<?> type) {
        var arena = fight.arena;
        var floor = arena.altar().getY();
        Vec3 fallback = null;

        for (int attempt = 0; attempt < 24; attempt++) {
            var x = arena.minX() + level.random.nextInt(arena.maxX() - arena.minX() + 1);
            var z = arena.minZ() + level.random.nextInt(arena.maxZ() - arena.minZ() + 1);

            if (!arena.contains(x + 0.5D, z + 0.5D)) {
                continue;
            }

            for (int dy = 4; dy >= -6; dy--) {
                var pos = new BlockPos(x, floor + dy, z);

                if (!level.isLoaded(pos) || level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()) {
                    continue;
                }

                var spot = new Vec3(x + 0.5D, floor + dy, z + 0.5D);

                if (!level.noCollision(type.getSpawnAABB(spot.x, spot.y, spot.z))) {
                    continue;
                }

                if (farFromFighters(level, fight, spot)) {
                    return spot;
                }

                if (fallback == null) {
                    fallback = spot;
                }

                break;
            }
        }

        return fallback;
    }

    private static boolean farFromFighters(ServerLevel level, ArenaFight fight, Vec3 spot) {
        for (var id : fight.fighters) {
            var player = level.getServer().getPlayerList().getPlayer(id);

            if (player != null && player.position().distanceToSqr(spot) < MIN_SPAWN_DISTANCE * MIN_SPAWN_DISTANCE) {
                return false;
            }
        }

        return true;
    }

    /** Every arena mob goes for the nearest fighter (neutral ones, like worshippers, made angry at them). */
    private static void target(ServerLevel level, ArenaFight fight, Mob mob) {
        ServerPlayer nearest = null;
        var best = Double.MAX_VALUE;

        for (var id : fight.fighters) {
            var player = level.getServer().getPlayerList().getPlayer(id);

            if (player != null && player.isAlive()) {
                var d = player.distanceToSqr(mob);

                if (d < best) {
                    best = d;
                    nearest = player;
                }
            }
        }

        if (nearest == null) {
            return;
        }

        if (mob instanceof NeutralMob neutral) {
            neutral.setPersistentAngerTarget(nearest.getUUID());
            neutral.startPersistentAngerTimer();
        }

        mob.setTarget(nearest);
    }

    /** Drops the dead and the vanished from the round's count, and re-aims any mob that lost its fighter. */
    private static void pruneMobs(ServerLevel level, ArenaFight fight) {
        var it = fight.mobs.iterator();

        while (it.hasNext()) {
            var entity = level.getEntity(it.next());

            if (!(entity instanceof Mob mob) || !mob.isAlive()) {
                it.remove();
                continue;
            }

            if (
                mob.getTarget() == null || !mob.getTarget().isAlive() || !(mob.getTarget() instanceof ServerPlayer p && fight.fighters
                    .contains(p.getUUID()))
            ) {
                target(level, fight, mob);
            }
        }
    }

    /** Mobs cannot leave: one found outside the border is put back on a spot inside. */
    private static void keepMobsInside(ServerLevel level, ArenaFight fight) {
        for (var id : fight.mobs) {
            if (level.getEntity(id) instanceof Mob mob && !fight.arena.contains(mob.getX(), mob.getZ())) {
                var spot = spawnPoint(level, fight, mob.getType());

                if (spot != null) {
                    mob.teleportTo(spot.x, spot.y, spot.z);
                    mob.getNavigation().stop();
                }
            }
        }
    }

    private static void updateBar(ServerLevel level, ArenaFight fight) {
        if (
            fight.kind == ArenaRoundKind.CHAMPION && fight.champion != null && level.getEntity(
                fight.champion
            ) instanceof LivingEntity champion
        ) {
            fight.bar.setName(Component.translatable("message.avp_predator.arena.champion", champion.getType().getDescription()));
            fight.bar.setProgress(Math.max(0.0F, Math.min(1.0F, champion.getHealth() / champion.getMaxHealth())));
            return;
        }

        fight.bar.setName(roundName(fight));
        var left = fight.toSpawn + fight.mobs.size();
        fight.bar.setProgress(fight.roundSize <= 0 ? 0.0F : Math.max(0.0F, Math.min(1.0F, left / (float) fight.roundSize)));
    }

    private static void completeRound(ServerLevel level, ArenaFight fight, long now) {
        // Honor for the round to every fighter still in it: 3, +5 special, +20 champion, times the offering (kept in
        // halves so x1.5 is exact).
        var extra = switch (fight.kind) {
            case SPECIAL -> 5;
            case CHAMPION -> 20;
            default -> 0;
        };

        for (var id : fight.fighters) {
            fight.earned.merge(id, (HONOR_PER_ROUND + extra) * fight.multiplier, Integer::sum);
            fight.roundsDone.merge(id, 1, Integer::sum);
        }

        dropRewards(level, fight);
        tellAll(level, fight, "round_complete", ChatFormatting.GREEN, fight.round);

        if (fight.rounds > 0 && fight.round >= fight.rounds) {
            // Every round of a set fight done: the same again as a bonus.
            for (var id : fight.fighters) {
                fight.earned.put(id, fight.earned.getOrDefault(id, 0) * 2);
            }

            end(level, fight, "won");
            return;
        }

        fight.nextRoundAt = now + REST;
        fight.bar.setProgress(1.0F);
    }

    /**
     * The altar's reward set (or, if it has none, the yautja healing items), as arena-only items in front of the altar.
     */
    private static void dropRewards(ServerLevel level, ArenaFight fight) {
        var altar = level.getBlockEntity(fight.center) instanceof ArenaAltarBlockEntity a ? a : null;
        var drops = new ArrayList<ItemStack>();

        if (altar != null && altar.hasRewards()) {
            for (var reward : altar.rewards()) {
                if (!reward.isEmpty()) {
                    drops.add(ArenaItems.arenaCopy(reward));
                }
            }
        } else {
            var count = 0;

            for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(PredatorItemTags.YAUTJA_HEALING_ITEMS)) {
                drops.add(ArenaItems.arenaCopy(new ItemStack(holder, fight.fighters.size())));

                if (++count >= 3) {
                    break;
                }
            }
        }

        var spot = insideNearAltar(fight.arena).add(0.0D, 0.5D, 0.0D);

        for (var stack : drops) {
            if (stack.isEmpty()) {
                continue;
            }

            var item = new ItemEntity(level, spot.x, spot.y, spot.z, stack);
            item.setDefaultPickUpDelay();
            // Allowed before it joins: the entity-load hook removes any arena-only item lying on the ground.
            fight.rewardDrops.add(item.getUUID());

            if (!level.addFreshEntity(item)) {
                fight.rewardDrops.remove(item.getUUID());
            }
        }
    }

    /**
     * The first spot inside the border on the line from the altar to the border's middle: where rewards land, so a
     * fighter never has to step out to collect them (the altar can stand outside its own border).
     */
    private static Vec3 insideNearAltar(Arena arena) {
        var from = Vec3.atBottomCenterOf(arena.altar());
        var to = Vec3.atBottomCenterOf(arena.centre());
        var steps = (int) Math.ceil(from.distanceTo(to)) + 1;

        for (int i = 0; i <= steps; i++) {
            var at = from.lerp(to, i / (double) Math.max(1, steps));

            if (arena.contains(at.x, at.z)) {
                // One step further in, clear of the edge.
                var inner = from.lerp(to, Math.min(1.0D, (i + 1.5D) / Math.max(1, steps)));
                return arena.contains(inner.x, inner.z) ? inner : at;
            }
        }

        return to;
    }

    /** INFINITE AMMO: each ammo stack in the loadout is kept topped up (arrows, and anything in arena_ammo). */
    private static void topUpAmmo(ServerPlayer player, ArenaFight fight) {
        if (!fight.loadout.infiniteAmmo()) {
            return;
        }

        var inventory = player.getInventory();
        // Per ammo item, the loadout's total (two stacks of arrows are one total of arrows, not two separate targets).
        var wanted = new java.util.LinkedHashMap<net.minecraft.world.item.Item, ItemStack>();

        for (var template : fight.loadout.slots()) {
            if (!template.isEmpty() && (template.is(ItemTags.ARROWS) || template.is(PredatorItemTags.ARENA_AMMO))) {
                var total = wanted.get(template.getItem());
                wanted.put(
                    template.getItem(),
                    total == null ? template.copy() : total.copyWithCount(total.getCount() + template.getCount())
                );
            }
        }

        for (var template : wanted.values()) {
            var have = 0;

            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);

                if (ArenaItems.isArenaItem(stack) && stack.is(template.getItem())) {
                    have += stack.getCount();
                }
            }

            if (have < template.getCount()) {
                inventory.add(ArenaItems.arenaCopy(template.copyWithCount(template.getCount() - have)));
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ dying and ending

    /**
     * Death in the arena doesn't count, even in hardcore: a fighter's killing blow is turned aside (before the totem
     * check) and they leave the fight at full health just behind the altar (its front faces the arena), in their own
     * gear.
     */
    public static void rescue(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        player.removeAllEffects();
        player.clearFire();
        player.fallDistance = 0.0F;
        player.getFoodData().setFoodLevel(Math.max(player.getFoodData().getFoodLevel(), 6));

        for (var fight : FIGHTS.values()) {
            if (fight.fighters.remove(player.getUUID())) {
                var state = player.level().getBlockState(fight.center);
                var front = state.hasProperty(HorizontalDirectionalBlock.FACING)
                    ? state.getValue(HorizontalDirectionalBlock.FACING)
                    : net.minecraft.core.Direction.NORTH;
                var spot = Vec3.atBottomCenterOf(fight.center.relative(front.getOpposite(), 2));
                var box = player.getDimensions(player.getPose());

                // Up to the first free space, as pushOut does: an altar built against a wall or a hillside put the
                // rescued fighter inside blocks to suffocate. Nowhere free, and they stand on the altar.
                for (int up = 0; up < 8 && !player.level().noCollision(player, box.makeBoundingBox(spot)); up++) {
                    spot = spot.add(0.0D, 1.0D, 0.0D);
                }

                if (!player.level().noCollision(player, box.makeBoundingBox(spot))) {
                    spot = Vec3.atBottomCenterOf(fight.center.above());
                }

                player.stopRiding();
                player.teleportTo(spot.x, spot.y, spot.z);
                player.setDeltaMovement(Vec3.ZERO);
                release(player, fight, false, true);
                player.displayClientMessage(
                    Component.translatable("message.avp_predator.arena.defeated", fight.round).withStyle(ChatFormatting.RED),
                    false
                );
                return;
            }
        }

        ArenaFightState.remove(player.getUUID());
    }

    /**
     * One fighter out: honor paid, off the bar, and their gear back - unless they are dead ({@code restore} false: a
     * respawn starts a new inventory, so the 5-second sweep hands the gear back once they are alive).
     */
    private static void release(ServerPlayer player, ArenaFight fight, boolean won, boolean restore) {
        ArenaFightState.remove(player.getUUID());
        fight.bar.removePlayer(player);

        if (restore && player.isAlive()) {
            var storage = ArenaStorage.get(player.server);
            // This restore already wipes the arena gear, so a pending wipe mark (set when they left for another
            // dimension) is spent here. Left set, the stranded-gear sweep wiped their real inventory moments later.
            storage.takeWipe(player.getUUID());
            storage.restore(player, true);
        }
        var halves = fight.earned.getOrDefault(player.getUUID(), 0);
        var honor = (halves + 1) / 2;
        var rounds = fight.roundsDone.getOrDefault(player.getUUID(), 0);

        // Out before MIN_ROUNDS_FOR_HONOR completed rounds: no honor, so a quick fight is not a cheap honor farm.
        if (rounds < MIN_ROUNDS_FOR_HONOR) {
            player.displayClientMessage(
                Component.translatable("message.avp_predator.arena.summary_short", rounds, MIN_ROUNDS_FOR_HONOR)
                    .withStyle(ChatFormatting.GRAY),
                false
            );
            return;
        }

        // Creative players get no reward.
        if (fight.creative.contains(player.getUUID()) || player.isCreative()) {
            player.displayClientMessage(
                Component.translatable("message.avp_predator.arena.summary_creative", fight.round).withStyle(ChatFormatting.GRAY),
                false
            );
            return;
        }

        if (honor > 0) {
            HonorLedger.get(player.server).add(player.getUUID(), honor, YautjaHonorConfig.unlockThreshold());
            // The payout can carry them past the unlock threshold.
            com.predator.common.gameplay.hunt.YautjaHonor.awardWorthyIfDue(player);
        }

        player.displayClientMessage(
            Component.translatable("message.avp_predator.arena.summary", fight.round, honor)
                .withStyle(won ? ChatFormatting.GREEN : ChatFormatting.GOLD),
            false
        );
    }

    /** The fight is over: everyone released, the arena's mobs and arena-only items gone, the arena unlocked. */
    private static void end(ServerLevel level, ArenaFight fight, String reason) {
        FIGHTS.remove(fight.arena.id());
        tellAll(level, fight, "end_" + reason, "won".equals(reason) ? ChatFormatting.GREEN : ChatFormatting.GOLD, fight.round);

        for (var id : new ArrayList<>(fight.fighters)) {
            var player = level.getServer().getPlayerList().getPlayer(id);

            if (player != null) {
                release(player, fight, "won".equals(reason), true);
            } else {
                ArenaFightState.remove(id);
                ArenaStorage.get(level.getServer()).markWipe(id);
            }
        }

        fight.fighters.clear();
        fight.bar.removeAllPlayers();

        for (var id : fight.mobs) {
            var entity = level.getEntity(id);

            if (entity != null) {
                entity.discard();
            }
        }

        var arena = fight.arena;

        for (
            var item : level.getEntitiesOfClass(
                ItemEntity.class,
                fightBox(arena).inflate(2.0D),
                item -> ArenaItems.isArenaItem(item.getItem())
            )
        ) {
            item.discard();
        }

        arena.setFighting(false);
        arena.settleUntil(level.getGameTime() + SETTLE_TICKS);
        SETTLING.merge(level.dimension(), level.getGameTime() + SETTLE_TICKS, Math::max);
        var manager = ArenaManager.get(level);

        if (manager != null) {
            manager.changed();
        }
    }

    private static void tellAll(ServerLevel level, ArenaFight fight, String key, ChatFormatting colour, Object... args) {
        var message = Component.translatable("message.avp_predator.arena." + key, args).withStyle(colour);

        for (var id : fight.fighters) {
            var player = level.getServer().getPlayerList().getPlayer(id);

            if (player != null) {
                player.displayClientMessage(message, true);
            }
        }
    }

    /** Anyone online, not fighting and alive, with gear still in storage, gets it back. */
    private static void restoreStranded(MinecraftServer server) {
        var storage = ArenaStorage.get(server);

        for (var player : server.getPlayerList().getPlayers()) {
            restoreOne(storage, player);
        }
    }

    private static void restoreOne(ArenaStorage storage, ServerPlayer player) {
        {
            if (!ArenaFightState.isFighting(player) && player.isAlive() && holdsArenaItem(player)) {
                ArenaStorage.stripArenaItems(player);
            }

            if (
                !ArenaFightState.isFighting(player) && player.isAlive() && storage.has(player.getUUID()) && !ArenaStorage.isViewing(
                    player.getUUID()
                )
            ) {
                if (storage.restore(player, storage.takeWipe(player.getUUID()))) {
                    player.displayClientMessage(
                        Component.translatable("message.avp_predator.arena.restored").withStyle(ChatFormatting.GREEN),
                        false
                    );
                }
            }
        }
    }

    /**
     * An arena mob whose fight is gone (the server restarted mid-round, or the fight ended while its chunk was
     * unloaded) removes itself the moment it loads.
     */
    public static void onEntityLoad(net.minecraft.world.entity.Entity entity) {
        if (entity.level().isClientSide) {
            return;
        }

        // Arena items exist only in the arena: a dropped one vanishes; only the engine's own reward drops may lie
        // there.
        if (entity instanceof ItemEntity item && ArenaItems.isArenaItem(item.getItem())) {
            for (var fight : FIGHTS.values()) {
                if (fight.rewardDrops.contains(item.getUUID())) {
                    return;
                }
            }

            item.discard();
            return;
        }

        // Anything a fighter throws out of their inventory during a fight - even an unmarked thing they crafted from
        // arena gear - is gone: it would otherwise lie there after the fight.
        if (
            entity instanceof ItemEntity item && item.getOwner() instanceof net.minecraft.world.entity.player.Player thrower
                && ArenaFightState.isFighting(thrower)
        ) {
            item.discard();
            return;
        }

        if (!isArenaMob(entity)) {
            return;
        }

        for (var fight : FIGHTS.values()) {
            if (fight.mobs.contains(entity.getUUID())) {
                return;
            }
        }

        entity.discard();
    }

    /** Where a fight happens: the border's box, from 16 below the altar's floor to 48 above it. */
    private static AABB fightBox(Arena arena) {
        var y = arena.altar().getY();
        return new AABB(arena.minX(), y - 16, arena.minZ(), arena.maxX() + 1, y + 48, arena.maxZ() + 1);
    }

    /**
     * Nobody else may enter: anything inside that is not a fighter, a round mob, or already there at the start is put
     * just outside the border. Spectators pass; riders and mounts of fighters stay. One box query per fight, twice a
     * second.
     */
    private static void keepOutsidersOut(ServerLevel level, ArenaFight fight) {
        var arena = fight.arena;

        for (var entity : level.getEntitiesOfClass(LivingEntity.class, fightBox(arena), e -> arena.contains(e.getX(), e.getZ()))) {
            var id = entity.getUUID();

            if (fight.fighters.contains(id) || fight.mobs.contains(id) || fight.allowed.contains(id) || entity.isSpectator()) {
                continue;
            }

            if (carriesFighter(entity, fight)) {
                continue;
            }

            // A minion born inside during the fight (an evoker's vexes, a slime's halves, a zombie's reinforcements)
            // joins the round: it must be killed too. Something that walked in from outside is put back out.
            if (
                entity instanceof Mob minion && minion instanceof net.minecraft.world.entity.monster.Enemy && minion.tickCount < 40
                    && nearArenaMob(level, fight, minion)
            ) {
                minion.addTag(MOB_TAG);
                minion.setPersistenceRequired();
                fight.mobs.add(id);
                target(level, fight, minion);
                continue;
            }

            pushOut(level, arena, entity);
        }
    }

    private static boolean nearArenaMob(ServerLevel level, ArenaFight fight, Mob minion) {
        for (var id : fight.mobs) {
            if (level.getEntity(id) instanceof Mob mob && mob.distanceToSqr(minion) <= 64.0D) {
                return true;
            }
        }

        return false;
    }

    private static boolean carriesFighter(net.minecraft.world.entity.Entity entity, ArenaFight fight) {
        for (var passenger : entity.getIndirectPassengers()) {
            if (fight.fighters.contains(passenger.getUUID())) {
                return true;
            }
        }

        var vehicle = entity.getVehicle();
        return vehicle != null && fight.fighters.contains(vehicle.getUUID());
    }

    /** Straight out from the border's middle to the first spot outside it, then up to the first free space. */
    private static void pushOut(ServerLevel level, Arena arena, LivingEntity entity) {
        var centre = arena.centre();
        var dx = entity.getX() - (centre.getX() + 0.5D);
        var dz = entity.getZ() - (centre.getZ() + 0.5D);
        var length = Math.sqrt(dx * dx + dz * dz);

        if (length < 1.0E-3D) {
            dx = 1.0D;
            dz = 0.0D;
            length = 1.0D;
        }

        dx /= length;
        dz /= length;
        var x = entity.getX();
        var z = entity.getZ();

        for (int step = 0; step < 96 && arena.contains(x, z); step++) {
            x += dx;
            z += dz;
        }

        x += dx;
        z += dz;
        var y = entity.getY();

        for (int up = 0; up < 8 && !level.noCollision(entity, entity.getDimensions(entity.getPose()).makeBoundingBox(x, y, z)); up++) {
            y += 1.0D;
        }

        entity.stopRiding();
        entity.teleportTo(x, y, z);
        entity.setDeltaMovement(Vec3.ZERO);

        if (entity instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("message.avp_predator.arena.keep_out").withStyle(ChatFormatting.RED), true);
        }
    }

    /**
     * Whether the one causing harm and the one harmed stand on opposite sides of a fighting arena's border. Returns at
     * once when no fight is running.
     */
    public static boolean acrossBorder(Level level, net.minecraft.world.entity.Entity attacker, net.minecraft.world.entity.Entity victim) {
        if (FIGHTS.isEmpty()) {
            return false;
        }

        for (var fight : FIGHTS.values()) {
            if (fight.dimension != level.dimension()) {
                continue;
            }

            var a = fight.arena.contains(attacker.getX(), attacker.getZ());
            var b = fight.arena.contains(victim.getX(), victim.getZ());

            if (a != b) {
                return true;
            }
        }

        return false;
    }

    static boolean holdsArenaItem(ServerPlayer player) {
        var inventory = player.getInventory();

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (ArenaItems.isArenaItem(inventory.getItem(i))) {
                return true;
            }
        }

        return false;
    }

    /** A new server never has a fight running: every arena unlocks, and no one is fighting. */
    public static void onServerStarted(MinecraftServer server) {
        FIGHTS.clear();
        ArenaFightState.clear();

        for (var level : server.getAllLevels()) {
            var manager = ArenaManager.get(level);

            if (manager == null) {
                continue;
            }

            var changed = false;

            for (var arena : manager.all()) {
                if (arena.fighting()) {
                    arena.setFighting(false);
                    changed = true;
                }
            }

            if (changed) {
                manager.changed();
            }
        }
    }

    /**
     * The server is stopping while players are still in it: every fight ends properly (gear back, honor paid) before
     * they are saved, rather than leaving gear to the next login.
     */
    public static void onServerStopping(MinecraftServer server) {
        for (var fight : new ArrayList<>(FIGHTS.values())) {
            var level = server.getLevel(fight.dimension);

            if (level != null) {
                try {
                    end(level, fight, "stopped");
                } catch (RuntimeException exception) {
                    com.predator.Predator.LOGGER.warn("Arena: could not end a fight cleanly on shutdown", exception);
                }
            }
        }

        FIGHTS.clear();
        ArenaFightState.clear();
    }

    /** Players inside the border of the arena whose altar centre is {@code center}. */
    public static int countInside(ServerLevel level, BlockPos center) {
        var manager = ArenaManager.get(level);

        if (manager == null) {
            return 0;
        }

        Arena arena = null;

        for (var candidate : manager.all()) {
            if (candidate.altar().equals(center)) {
                arena = candidate;
                break;
            }
        }

        if (arena == null) {
            return 0;
        }

        var count = 0;

        for (var player : level.players()) {
            if (!player.isSpectator() && arena.contains(player.getX(), player.getZ())) {
                count++;
            }
        }

        return count;
    }
}
