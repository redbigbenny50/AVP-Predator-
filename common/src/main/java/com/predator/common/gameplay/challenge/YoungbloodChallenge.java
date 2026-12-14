package com.predator.common.gameplay.challenge;

import com.predator.Predator;
import com.predator.common.config.YautjaHonorConfig;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaArmorVariant;
import com.predator.common.gameplay.entity.living.yautja.YautjaTier;
import com.predator.common.gameplay.hunt.HonorLedger;
import com.predator.common.gameplay.hunt.YautjaHonor;
import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.PredatorGameRules;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Youngblood Challenge: three Youngbloods (Celtic, Chopper, Scar) wait in desert, badlands or savanna (never
 * jungle) with their AI off, and challenge a passing player to one-on-one duels. Joining helpers or running brings all
 * three in at once; dying makes them cloak and leave. Winning all three duels gives Blood to Rights, any other win
 * Three's a Crowd (bonus honor from YautjaHonorConfig, none for a coward). Nothing runs in a level with no challenge;
 * the spawn roll is once per player per in-game day.
 */
public final class YoungbloodChallenge {

    /** Every challenge yautja carries this entity tag, so a stray one can always tell it was part of a challenge. */
    public static final String MEMBER_TAG = "avp_youngblood_challenge";

    public static final ResourceLocation BLOOD_TO_RIGHTS = ResourceLocation.fromNamespaceAndPath("avp_predator", "hunt/blood_to_rights");

    public static final ResourceLocation THREES_A_CROWD = ResourceLocation.fromNamespaceAndPath("avp_predator", "hunt/threes_a_crowd");

    private static final double ANNOUNCE_RANGE = 24.0;

    private static final double CHALLENGE_RANGE = 12.0;

    /** Further than this from the three, once challenged, is running away. */
    private static final double COWARD_RANGE = 32.0;

    /** A coward this far away is gone; the three give up and leave. */
    private static final double GIVE_UP_RANGE = 96.0;

    /** An announced player who walks this far off without accepting is let go; the three go back to waiting. */
    private static final double FORGET_RANGE = 48.0;

    private static final long WAIT_TIMEOUT_TICKS = 12000L;

    /** One of them attacks after 30 seconds even if the potions are not drunk. */
    private static final long POTION_WAIT_TICKS = 600L;

    private static final int STEP_TICKS = 30;

    private static final double STEP_SPEED = 0.12;

    private static final double STEP_FORWARD = 3.0;

    private static final double STEP_BACK = 6.0;

    private static final int SPAWN_CHECK_INTERVAL = 200;

    private static final TagKey<Biome> IS_DESERT = TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("c", "is_desert"));

    /** One of each armour. */
    private static final YautjaArmorVariant[] ARMOURS = {
        YautjaArmorVariant.CELTIC,
        YautjaArmorVariant.CHOPPER,
        YautjaArmorVariant.SCAR
    };

    private YoungbloodChallenge() {}

    // =========================================================================================== state

    enum Phase {
        /** Standing, nobody near yet. */
        WAITING,
        /** First message sent to {@link Group#challenger}; waiting for them to come closer. */
        ANNOUNCED,
        /** Second message sent; they have stepped forward and offer the first strike. */
        CHALLENGED,
        /** One-on-one with {@link Group#duelist}. */
        DUEL,
        /** Between duels: potions dropped, waiting for them to be drunk. */
        INTERVAL,
        /** All of them at once - the honorable fight was broken, or the player ran. */
        MELEE
    }

    static final class Group {

        UUID id = UUID.randomUUID();

        ResourceLocation dimension;

        BlockPos anchor = BlockPos.ZERO;

        final List<UUID> members = new ArrayList<>();

        @Nullable
        UUID challenger;

        Phase phase = Phase.WAITING;

        boolean honorable = true;

        boolean coward;

        /**
         * A member died some other way than at the challenger's hand in a fair fight (lava, a fall, a dispenser).
         * Saved. Such a challenge ends without rewards: before, the deaths counted as wins and the full honorable
         * reward was paid with no duel fought.
         */
        boolean voided;

        @Nullable
        UUID duelist;

        long phaseStart;

        long spawnedAt;

        boolean drankHealing;

        boolean drankRegen;

        /** Not saved: who is stepping where, and until when (a step lost to a reload is just skipped). */
        final Map<UUID, Vec3> stepTo = new HashMap<>();

        final Map<UUID, Long> stepUntil = new HashMap<>();

        /** Not saved: members defending themselves from something that is not part of the challenge. */
        final Map<UUID, UUID> defending = new HashMap<>();
    }

    public static final class Store extends SavedData {

        private static final String FILE_ID = "avp_predator_youngblood_challenges";

        final Map<UUID, Group> groups = new LinkedHashMap<>();

        /** Player -> the last in-game day their spawn chance was rolled. */
        final Map<UUID, Long> rolledDay = new HashMap<>();

        /** Not saved: member yautja -> its group, rebuilt as groups load. */
        final Map<UUID, Group> byMember = new HashMap<>();

        static Store get(ServerLevel anyLevel) {
            return anyLevel.getServer()
                .overworld()
                .getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(Store::new, Store::load, null), FILE_ID);
        }

        void add(Group group) {
            groups.put(group.id, group);
            group.members.forEach(member -> byMember.put(member, group));
            setDirty();
        }

        void remove(Group group) {
            groups.remove(group.id);
            group.members.forEach(byMember::remove);
            setDirty();
        }

        static Store load(CompoundTag tag, HolderLookup.Provider registries) {
            var store = new Store();
            var list = tag.getList("groups", Tag.TAG_COMPOUND);

            for (var i = 0; i < list.size(); i++) {
                var compound = list.getCompound(i);
                var group = new Group();

                try {
                    group.id = compound.getUUID("id");
                    group.dimension = ResourceLocation.parse(compound.getString("dimension"));
                    group.anchor = NbtUtils.readBlockPos(compound, "anchor").orElse(BlockPos.ZERO);
                    group.phase = Phase.valueOf(compound.getString("phase"));
                } catch (RuntimeException exception) {
                    continue;
                }

                var members = compound.getList("members", Tag.TAG_INT_ARRAY);

                for (var j = 0; j < members.size(); j++) {
                    group.members.add(NbtUtils.loadUUID(members.get(j)));
                }

                group.challenger = compound.hasUUID("challenger") ? compound.getUUID("challenger") : null;
                group.duelist = compound.hasUUID("duelist") ? compound.getUUID("duelist") : null;
                group.honorable = compound.getBoolean("honorable");
                group.coward = compound.getBoolean("coward");
                group.voided = compound.getBoolean("voided");
                group.phaseStart = compound.getLong("phaseStart");
                group.spawnedAt = compound.getLong("spawnedAt");
                group.drankHealing = compound.getBoolean("drankHealing");
                group.drankRegen = compound.getBoolean("drankRegen");
                store.groups.put(group.id, group);
                group.members.forEach(member -> store.byMember.put(member, group));
            }

            var rolled = tag.getCompound("rolledDay");

            for (var key : rolled.getAllKeys()) {
                try {
                    store.rolledDay.put(UUID.fromString(key), rolled.getLong(key));
                } catch (IllegalArgumentException ignored) {
                    // a hand-edited key; dropped
                }
            }

            return store;
        }

        @Override
        public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
            var list = new ListTag();

            for (var group : groups.values()) {
                var compound = new CompoundTag();
                compound.putUUID("id", group.id);
                compound.putString("dimension", group.dimension.toString());
                compound.put("anchor", NbtUtils.writeBlockPos(group.anchor));
                compound.putString("phase", group.phase.name());

                var members = new ListTag();
                group.members.forEach(member -> members.add(NbtUtils.createUUID(member)));
                compound.put("members", members);

                if (group.challenger != null) {
                    compound.putUUID("challenger", group.challenger);
                }

                if (group.duelist != null) {
                    compound.putUUID("duelist", group.duelist);
                }

                compound.putBoolean("honorable", group.honorable);
                compound.putBoolean("coward", group.coward);
                compound.putBoolean("voided", group.voided);
                compound.putLong("phaseStart", group.phaseStart);
                compound.putLong("spawnedAt", group.spawnedAt);
                compound.putBoolean("drankHealing", group.drankHealing);
                compound.putBoolean("drankRegen", group.drankRegen);
                list.add(compound);
            }

            tag.put("groups", list);

            var rolled = new CompoundTag();
            rolledDay.forEach((player, day) -> rolled.putLong(player.toString(), day));
            tag.put("rolledDay", rolled);

            return tag;
        }
    }

    // =========================================================================================== ticking

    /** Registered in Predator's post-level-tick. */
    public static void tickLevel(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        var store = Store.get(serverLevel);
        var now = serverLevel.getGameTime();

        if (serverLevel.dimension() == Level.OVERWORLD && now % SPAWN_CHECK_INTERVAL == 0) {
            trySpawn(serverLevel, store);
        }

        if (store.groups.isEmpty()) {
            return;
        }

        var dimension = serverLevel.dimension().location();

        for (var group : new ArrayList<>(store.groups.values())) {
            if (!dimension.equals(group.dimension)) {
                continue;
            }

            tickSteps(serverLevel, group, now);

            if (now % 10 == 0) {
                tickGroup(serverLevel, store, group, now);
            }
        }
    }

    private static void tickGroup(ServerLevel level, Store store, Group group, long now) {
        var members = loadedMembers(level, group);

        if (!members.isEmpty()) {
            // The ground follows the fight: a chase that leads them away from where they spawned no longer leaves
            // the challenge frozen (and its members stranded) once that spot unloads.
            var at = members.getFirst().blockPosition();

            if (!at.equals(group.anchor)) {
                group.anchor = at;
                store.setDirty();
            }
        } else {
            // Unloaded is not gone: nothing happens while the challenge's ground is not loaded.
            if (!level.isLoaded(group.anchor) || !level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(group.anchor))) {
                return;
            }

            store.remove(group);
            return;
        }

        var challenger = group.challenger == null ? null : level.getServer().getPlayerList().getPlayer(group.challenger);

        switch (group.phase) {
            case WAITING -> {
                var nearest = nearestCandidate(level, members.getFirst(), ANNOUNCE_RANGE);

                if (nearest != null) {
                    group.challenger = nearest.getUUID();
                    enter(store, group, Phase.ANNOUNCED, now);
                    message(nearest, "message.avp_predator.youngblood_challenge.issue", ChatFormatting.GOLD);
                } else if (now - group.spawnedAt > WAIT_TIMEOUT_TICKS) {
                    leave(level, store, group, members);
                    return;
                }
            }
            case ANNOUNCED -> {
                if (challenger == null || challenger.level() != level || distanceTo(challenger, members) > FORGET_RANGE) {
                    group.challenger = null;
                    enter(store, group, Phase.WAITING, now);
                } else if (distanceTo(challenger, members) <= CHALLENGE_RANGE) {
                    enter(store, group, Phase.CHALLENGED, now);
                    members.forEach(member -> step(group, member, challenger.position(), STEP_FORWARD, now));
                    message(challenger, "message.avp_predator.youngblood_challenge.one_on_one", ChatFormatting.GOLD);
                }
            }
            case CHALLENGED, DUEL, INTERVAL -> {
                if (challenger == null) {
                    // Offline: there is nobody to fight. They leave, no reward.
                    leave(level, store, group, members);
                    return;
                }

                if (challenger.level() != level || distanceTo(challenger, members) > COWARD_RANGE) {
                    coward(store, group, challenger, now);
                } else if (group.phase == Phase.INTERVAL) {
                    var drankBoth = group.drankHealing && group.drankRegen;

                    if (drankBoth || now - group.phaseStart >= POTION_WAIT_TICKS) {
                        startDuel(store, group, members.get(level.random.nextInt(members.size())), now);
                    }
                }
            }
            case MELEE -> {
                if (challenger == null || challenger.level() != level || distanceTo(challenger, members) > GIVE_UP_RANGE) {
                    leave(level, store, group, members);
                    return;
                }
            }
        }

        applyControl(level, group, members, challenger);
    }

    /** Who has their AI on, and at whom; everyone else stands still and faces the challenger. */
    private static void applyControl(ServerLevel level, Group group, List<Yautja> members, @Nullable ServerPlayer challenger) {
        for (var member : members) {
            var defendingFrom = group.defending.get(member.getUUID());

            if (defendingFrom != null) {
                var attacker = level.getEntity(defendingFrom);

                if (attacker instanceof LivingEntity living && living.isAlive() && member.distanceTo(living) < 32.0) {
                    member.setNoAi(false);

                    if (member.getTarget() != living) {
                        member.setTarget(living);
                    }

                    continue;
                }

                // The threat is gone: back to waiting.
                group.defending.remove(member.getUUID());
            }

            var fighting = group.phase == Phase.MELEE || (group.phase == Phase.DUEL && member.getUUID().equals(group.duelist));

            if (fighting && challenger != null) {
                member.setNoAi(false);

                if (member.getTarget() != challenger) {
                    member.setTarget(challenger);
                }
            } else {
                hold(member, challenger);
            }
        }
    }

    private static void hold(Yautja member, @Nullable Player faceTowards) {
        member.setNoAi(true);
        member.setTarget(null);

        if (faceTowards != null) {
            face(member, faceTowards.position());
        }
    }

    private static void face(Yautja member, Vec3 at) {
        var yaw = (float) (Mth.atan2(at.z - member.getZ(), at.x - member.getX()) * Mth.RAD_TO_DEG) - 90.0F;

        member.setYRot(yaw);
        member.setYHeadRot(yaw);
        member.setYBodyRot(yaw);
    }

    /** Steps every tick, for the short walk forward (the challenge) and back (standing aside for a duel). */
    private static void tickSteps(ServerLevel level, Group group, long now) {
        if (group.stepTo.isEmpty()) {
            return;
        }

        for (var iterator = group.stepTo.entrySet().iterator(); iterator.hasNext();) {
            var entry = iterator.next();
            var until = group.stepUntil.getOrDefault(entry.getKey(), 0L);

            if (!(level.getEntity(entry.getKey()) instanceof Yautja member) || now >= until || !member.isNoAi()) {
                iterator.remove();
                group.stepUntil.remove(entry.getKey());
                continue;
            }

            var target = entry.getValue();
            var flat = new Vec3(target.x - member.getX(), 0.0, target.z - member.getZ());

            if (flat.lengthSqr() < 0.04) {
                iterator.remove();
                group.stepUntil.remove(entry.getKey());
                continue;
            }

            var move = flat.normalize().scale(STEP_SPEED);

            // MoverType.SELF collides like walking, and the position change drives the walk animation.
            member.move(MoverType.SELF, new Vec3(move.x, member.onGround() ? -0.08 : -0.2, move.z));
        }
    }

    /** Starts a member walking {@code distance} blocks toward (positive) or away from (negative) a point. */
    private static void step(Group group, Yautja member, Vec3 towards, double distance, long now) {
        var flat = new Vec3(towards.x - member.getX(), 0.0, towards.z - member.getZ());

        if (flat.lengthSqr() < 1.0E-4) {
            return;
        }

        var to = member.position().add(flat.normalize().scale(distance));

        group.stepTo.put(member.getUUID(), to);
        group.stepUntil.put(member.getUUID(), now + STEP_TICKS + (long) (Math.abs(distance) / STEP_SPEED));
    }

    private static void enter(Store store, Group group, Phase phase, long now) {
        group.phase = phase;
        group.phaseStart = now;
        store.setDirty();
    }

    private static void startDuel(Store store, Group group, Yautja opponent, long now) {
        group.duelist = opponent.getUUID();
        group.drankHealing = false;
        group.drankRegen = false;
        enter(store, group, Phase.DUEL, now);

        // The others stand aside.
        if (opponent.level() instanceof ServerLevel level) {
            for (var member : loadedMembers(level, group)) {
                if (member != opponent) {
                    step(group, member, opponent.position(), -STEP_BACK, now);
                }
            }
        }
    }

    // =========================================================================================== events

    /** From MixinLivingEntity_HonorLiveFire, after any hurt that landed. */
    public static void onHurt(LivingEntity victim, DamageSource source) {
        if (
            !(victim instanceof Yautja yautja) || !(yautja.level() instanceof ServerLevel level) || !yautja.getTags().contains(MEMBER_TAG)
        ) {
            return;
        }

        var store = Store.get(level);
        var group = store.byMember.get(yautja.getUUID());

        if (group == null) {
            return;
        }

        var attacker = source.getEntity();

        if (attacker == null) {
            return;
        }

        var now = level.getGameTime();
        var byChallenger = group.challenger != null && attacker.getUUID().equals(group.challenger);
        var byHelper = !byChallenger && isHelper(attacker);

        switch (group.phase) {
            case WAITING, ANNOUNCED -> {
                if (attacker instanceof ServerPlayer player && !player.isSpectator()) {
                    // A player who strikes first accepts the challenge on the spot.
                    group.challenger = player.getUUID();
                    startDuel(store, group, yautja, now);
                } else if (attacker instanceof LivingEntity) {
                    group.defending.put(yautja.getUUID(), attacker.getUUID());
                }
            }
            case CHALLENGED, INTERVAL -> {
                if (byChallenger) {
                    startDuel(store, group, yautja, now);
                } else if (byHelper) {
                    breakFight(store, group, now);
                } else if (attacker instanceof LivingEntity) {
                    group.defending.put(yautja.getUUID(), attacker.getUUID());
                }
            }
            case DUEL -> {
                if ((byChallenger && !yautja.getUUID().equals(group.duelist)) || byHelper) {
                    breakFight(store, group, now);
                } else if (!byChallenger && attacker instanceof LivingEntity && !yautja.getUUID().equals(group.duelist)) {
                    group.defending.put(yautja.getUUID(), attacker.getUUID());
                }
            }
            case MELEE -> {}
        }
    }

    /**
     * Another player, someone's pet, or a hired human (avp_human's marines and the like): any of them joining in brings
     * all three into the fight. Wild mobs are not helpers; a yautja they hit just defends itself.
     */
    private static boolean isHelper(Entity attacker) {
        if (attacker instanceof Player) {
            return true;
        }

        if (attacker instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null) {
            return true;
        }

        return "avp_human".equals(BuiltInRegistries.ENTITY_TYPE.getKey(attacker.getType()).getNamespace());
    }

    private static void breakFight(Store store, Group group, long now) {
        group.honorable = false;
        group.stepTo.clear();
        group.stepUntil.clear();
        enter(store, group, Phase.MELEE, now);
    }

    private static void coward(Store store, Group group, ServerPlayer challenger, long now) {
        group.honorable = false;
        group.coward = true;
        group.stepTo.clear();
        group.stepUntil.clear();
        enter(store, group, Phase.MELEE, now);
        message(challenger, "message.avp_predator.youngblood_challenge.coward", ChatFormatting.RED);
    }

    /** From MixinLivingEntity_YautjaTaunt, once per death. */
    public static void onDeath(ServerLevel level, LivingEntity dead, DamageSource source) {
        var store = Store.get(level);

        if (store.groups.isEmpty()) {
            return;
        }

        var now = level.getGameTime();

        // The challenger died: the three cloak and leave.
        if (dead instanceof ServerPlayer player) {
            for (var group : new ArrayList<>(store.groups.values())) {
                if (player.getUUID().equals(group.challenger) && group.phase.ordinal() >= Phase.CHALLENGED.ordinal()) {
                    if (
                        level.getServer()
                            .getLevel(
                                net.minecraft.resources.ResourceKey.create(Registries.DIMENSION, group.dimension)
                            ) instanceof ServerLevel home
                    ) {
                        leave(home, store, group, loadedMembers(home, group));
                    } else {
                        store.remove(group);
                    }
                }
            }

            return;
        }

        if (!(dead instanceof Yautja yautja)) {
            return;
        }

        var group = store.byMember.get(yautja.getUUID());

        if (group == null) {
            return;
        }

        // Vanilla's hurt runs die() before it returns, so for a killing blow the hurt hook comes too late (the member
        // is already gone). The blow is read as a hit here first: a challenger's one-hit opener starts the duel and
        // wins it below, and a kill of a non-duelist mid-duel breaks the fight, as a hit would.
        onHurt(yautja, source);

        group.members.remove(yautja.getUUID());
        store.byMember.remove(yautja.getUUID());
        group.defending.remove(yautja.getUUID());
        store.setDirty();

        var challenger = group.challenger == null ? null : level.getServer().getPlayerList().getPlayer(group.challenger);
        var remaining = loadedMembers(level, group);

        // The challenger's own kill: their blow, or a death they set up with no attacker of its own (their Fire Aspect
        // or Flame burning, their weapon's poison), which the game still credits to them.
        var byChallenger = challenger != null
            && (source.getEntity() == challenger || (source.getEntity() == null && yautja.getKillCredit() == challenger));
        // Their tamed pet's kill: counts in the melee (a pet joining is what turns a duel into one), never in a duel.
        var byChallengersPet = challenger != null
            && source.getEntity() instanceof net.minecraft.world.entity.OwnableEntity pet
            && challenger.getUUID().equals(pet.getOwnerUUID());

        var wonDuel = group.phase == Phase.DUEL
            && yautja.getUUID().equals(group.duelist)
            && byChallenger;

        // Only the challenger's own kills count: in a duel, or in the melee once the fair fight was broken.
        var fairKill = wonDuel || (group.phase == Phase.MELEE && (byChallenger || byChallengersPet));

        if (!fairKill && group.phase.ordinal() >= Phase.ANNOUNCED.ordinal()) {
            group.voided = true;
        }

        if (group.members.isEmpty()) {
            finish(store, group, challenger);
            return;
        }

        if (wonDuel) {
            group.duelist = null;
            enter(store, group, Phase.INTERVAL, now);
            group.drankHealing = false;
            group.drankRegen = false;

            // The others drop a healing and a regeneration potion.
            var dropper = remaining.isEmpty() ? yautja : remaining.getFirst();

            dropPotion(level, dropper, challenger, PotionContents.createItemStack(Items.POTION, Potions.HEALING));
            dropPotion(level, dropper, challenger, PotionContents.createItemStack(Items.POTION, Potions.REGENERATION));
        }
    }

    /** From MixinPotionItem_ChallengeDrink - a challenger drinking between duels. */
    public static void onDrink(ServerPlayer player, PotionContents contents) {
        var store = Store.get(player.serverLevel());

        for (var group : store.groups.values()) {
            if (group.phase != Phase.INTERVAL || !player.getUUID().equals(group.challenger)) {
                continue;
            }

            for (var effect : contents.getAllEffects()) {
                if (effect.getEffect().is(net.minecraft.world.effect.MobEffects.HEAL)) {
                    group.drankHealing = true;
                }

                if (effect.getEffect().is(net.minecraft.world.effect.MobEffects.REGENERATION)) {
                    group.drankRegen = true;
                }
            }

            store.setDirty();
        }
    }

    /**
     * Clan rep for winning all three one on one; GROUP_WIN_REP is for beating them at once. A coward's win pays none.
     */
    private static final int HONORABLE_WIN_REP = 100;

    private static final int GROUP_WIN_REP = 30;

    private static void finish(Store store, Group group, @Nullable ServerPlayer challenger) {
        store.remove(group);

        if (challenger == null) {
            return;
        }

        // Won by deaths the challenger did not deal: no achievement, honor or rep.
        if (group.voided) {
            message(challenger, "message.avp_predator.youngblood_challenge.voided", ChatFormatting.GRAY);
            return;
        }

        var ledger = HonorLedger.get(challenger.server);

        if (group.honorable && !group.coward && group.phase != Phase.MELEE) {
            YautjaHonor.award(challenger, BLOOD_TO_RIGHTS);
            ledger.add(challenger.getUUID(), YautjaHonorConfig.challengeHonorableBonus(), YautjaHonorConfig.unlockThreshold());
            message(challenger, "message.avp_predator.youngblood_challenge.won_honorably", ChatFormatting.LIGHT_PURPLE);
            // General rep plus bonus rep with the yautja's clan (that clan in full, every other clan a tenth).
            com.predator.common.gameplay.clan.ClanReputation.spread(
                challenger,
                com.predator.common.gameplay.clan.YautjaClan.JUNGLE,
                HONORABLE_WIN_REP,
                "won the challenge honorably"
            );
        } else {
            // A coward who wins still gets Three's a Crowd, but no bonus honor.
            YautjaHonor.award(challenger, THREES_A_CROWD);

            if (!group.coward) {
                ledger.add(challenger.getUUID(), YautjaHonorConfig.challengeGroupBonus(), YautjaHonorConfig.unlockThreshold());
                com.predator.common.gameplay.clan.ClanReputation.spread(
                    challenger,
                    com.predator.common.gameplay.clan.YautjaClan.JUNGLE,
                    GROUP_WIN_REP,
                    "won the challenge"
                );
            }
        }

        YautjaHonor.awardWorthyIfDue(challenger);
    }

    // =========================================================================================== spawning

    private static void trySpawn(ServerLevel level, Store store) {
        if (PredatorGameRules.areYoungbloodChallengesDisabled(level) || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            return;
        }

        var chance = YautjaHonorConfig.challengeChancePerDay();

        if (chance <= 0) {
            return;
        }

        // Game time, not day time: day time stops when doDaylightCycle is off and jumps with /time set.
        var day = level.getGameTime() / 24000L;

        for (var player : level.players()) {
            if (player.isSpectator() || player.isCreative()) {
                continue;
            }

            var last = store.rolledDay.get(player.getUUID());

            if (last != null && last == day) {
                continue;
            }

            var biome = level.getBiome(player.blockPosition());
            // Desert, badlands and savanna only, kept apart from where yautja normally spawn; a jungle-tagged biome is
            // refused even if a mod also tags it one of the others.
            var allowed = !biome.is(BiomeTags.IS_JUNGLE)
                && (biome.is(BiomeTags.IS_BADLANDS) || biome.is(BiomeTags.IS_SAVANNA) || biome.is(IS_DESERT) || biome.is(Biomes.DESERT));

            // The day's roll is only spent once the player is somewhere it could happen.
            if (!allowed) {
                continue;
            }

            store.rolledDay.put(player.getUUID(), day);
            store.setDirty();

            if (level.random.nextInt(chance) != 0 || hasGroupNear(store, level, player.blockPosition())) {
                continue;
            }

            spawnNear(level, store, player);
        }
    }

    private static boolean hasGroupNear(Store store, ServerLevel level, BlockPos pos) {
        var dimension = level.dimension().location();

        for (var group : store.groups.values()) {
            if (dimension.equals(group.dimension) && group.anchor.distSqr(pos) < 256.0 * 256.0) {
                return true;
            }
        }

        return false;
    }

    private static void spawnNear(ServerLevel level, Store store, ServerPlayer player) {
        for (var attempt = 0; attempt < 8; attempt++) {
            var angle = level.random.nextDouble() * Math.PI * 2.0;
            var distance = 30.0 + level.random.nextDouble() * 10.0;
            var x = Mth.floor(player.getX() + Math.cos(angle) * distance);
            var z = Mth.floor(player.getZ() + Math.sin(angle) * distance);

            if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
                continue;
            }

            var center = groundAt(level, x, z);

            if (center == null) {
                continue;
            }

            // Side by side, across the line to the player.
            var toPlayer = new Vec3(player.getX() - center.getX(), 0.0, player.getZ() - center.getZ()).normalize();
            var across = new Vec3(-toPlayer.z, 0.0, toPlayer.x);
            var spots = new ArrayList<BlockPos>();

            for (var i = -1; i <= 1; i++) {
                var spot = groundAt(level, Mth.floor(center.getX() + across.x * 2.5 * i), Mth.floor(center.getZ() + across.z * 2.5 * i));

                if (spot != null) {
                    spots.add(spot);
                }
            }

            if (spots.size() < 3) {
                continue;
            }

            var group = new Group();
            group.dimension = level.dimension().location();
            group.anchor = center;
            group.spawnedAt = level.getGameTime();
            group.phaseStart = group.spawnedAt;

            for (var i = 0; i < 3; i++) {
                var yautja = PredatorEntityTypes.YAUTJA.get().create(level);

                if (yautja == null) {
                    return;
                }

                var spot = spots.get(i);
                var yaw = (float) (Mth.atan2(player.getZ() - spot.getZ(), player.getX() - spot.getX()) * Mth.RAD_TO_DEG) - 90.0F;

                yautja.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, yaw, 0.0F);
                yautja.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
                yautja.setTier(YautjaTier.YOUNGBLOOD);
                yautja.setArmorVariant(ARMOURS[i]);
                yautja.setPersistenceRequired();
                yautja.addTag(MEMBER_TAG);
                yautja.setNoAi(true);
                level.addFreshEntity(yautja);
                group.members.add(yautja.getUUID());
            }

            store.add(group);
            Predator.LOGGER.info("Youngblood challenge appeared at {} near {}", center, player.getName().getString());

            return;
        }
    }

    /** Dry, solid, open-sky ground at a column, or null. */
    private static @Nullable BlockPos groundAt(ServerLevel level, int x, int z) {
        // The side spots can fall in the next chunk over; never load one just to look.
        if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
            return null;
        }
        var y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        var pos = new BlockPos(x, y, z);
        var below = pos.below();

        if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(below).isEmpty()) {
            return null;
        }

        // Not on a branch in a tree's crown.
        if (com.predator.common.gameplay.entity.living.yautja.YautjaSpawning.isInTree(level, pos)) {
            return null;
        }

        if (!level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) {
            return null;
        }

        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir() || !level.getBlockState(pos.above(2)).isAir()) {
            return null;
        }

        return pos;
    }

    // =========================================================================================== helpers

    /** {@return true if this yautja is in a running challenge} - read by Yautja to tidy up strays. */
    public static boolean isMember(ServerLevel level, UUID yautja) {
        return Store.get(level).byMember.containsKey(yautja);
    }

    /**
     * Who a challenge yautja may target. {@return null to use the normal rules}, or the answer. While the honorable
     * fight runs, only the challenger and whatever is attacking it; in the melee, the challenger is always fair game.
     */
    public static @Nullable Boolean targetRule(Yautja yautja, LivingEntity target) {
        if (!yautja.getTags().contains(MEMBER_TAG) || !(yautja.level() instanceof ServerLevel level)) {
            return null;
        }

        var group = Store.get(level).byMember.get(yautja.getUUID());

        if (group == null) {
            return null;
        }

        var isChallenger = target.getUUID().equals(group.challenger);
        var defendingFrom = group.defending.get(yautja.getUUID());

        if (defendingFrom != null && defendingFrom.equals(target.getUUID())) {
            return true;
        }

        if (group.phase == Phase.MELEE) {
            return isChallenger ? Boolean.TRUE : null;
        }

        return isChallenger && group.phase == Phase.DUEL && yautja.getUUID().equals(group.duelist);
    }

    private static List<Yautja> loadedMembers(ServerLevel level, Group group) {
        var found = new ArrayList<Yautja>();

        for (var id : group.members) {
            if (level.getEntity(id) instanceof Yautja yautja && yautja.isAlive()) {
                found.add(yautja);
            }
        }

        return found;
    }

    private static double distanceTo(Player player, List<Yautja> members) {
        var nearest = Double.MAX_VALUE;

        for (var member : members) {
            nearest = Math.min(nearest, player.distanceTo(member));
        }

        return nearest;
    }

    private static @Nullable ServerPlayer nearestCandidate(ServerLevel level, Yautja from, double range) {
        ServerPlayer best = null;
        var bestDistance = range * range;

        for (var player : level.players()) {
            if (player.isSpectator() || player.isCreative()) {
                continue;
            }

            var distance = player.distanceToSqr(from);

            if (distance <= bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }

        return best;
    }

    private static void dropPotion(ServerLevel level, Yautja from, ServerPlayer towards, net.minecraft.world.item.ItemStack stack) {
        var item = new ItemEntity(level, from.getX(), from.getEyeY() - 0.3, from.getZ(), stack);
        var toss = towards.position().subtract(from.position());
        var flat = new Vec3(toss.x, 0.0, toss.z);

        if (flat.lengthSqr() > 1.0E-4) {
            flat = flat.normalize().scale(Math.min(0.45, flat.length() * 0.08));
        }

        item.setDeltaMovement(flat.x, 0.25, flat.z);
        item.setPickUpDelay(10);
        level.addFreshEntity(item);
    }

    /** They cloak and leave: smoke, the smoke-bomb sound, and they are gone (no drops). */
    private static void leave(ServerLevel level, Store store, Group group, List<Yautja> members) {
        for (var member : members) {
            level.sendParticles(
                net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
                member.getX(),
                member.getY() + 1.0,
                member.getZ(),
                30,
                0.6,
                0.8,
                0.6,
                0.02
            );
            level.playSound(null, member.blockPosition(), PredatorSoundEvents.YAUTJA_SMOKE_BOMB.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            member.discard();
        }

        store.remove(group);
    }

    private static void message(ServerPlayer player, String key, ChatFormatting colour) {
        player.sendSystemMessage(Component.translatable(key).withStyle(colour));
    }
}
