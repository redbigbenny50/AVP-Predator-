package com.predator.common.gameplay.entity.living.worshipper;

import com.predator.common.gameplay.entity.projectile.SpearProjectile;
import com.predator.common.gameplay.item.combistick.SpearItem;
import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.item.PredatorItems;
import com.predator.common.registry.tag.PredatorEntityTypeTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Nov 8 - the worshippers: the ancient people of AVP (2004) who serve the yautja.
 * <h2>His rulings</h2>
 * <ul>
 * <li>Structure like the colonists: one base model, the job is an outfit worn over it (never obtainable). Two spawn
 * eggs: the Worshipper (occasionally a Chosen) and the Warrior, which is its own entity type.</li>
 * <li>Pillager-style arms; skin a 50/50 villager/pillager blend (the textures and model carry that).</li>
 * <li>AI from Guard Villagers: defend the village from threats. NEUTRAL - hit a worshipper outside the arena and the
 * village turns on you: warriors throw spears and close to melee, the rest fight with iron swords and bows. It cools
 * down again over time, like zombified piglins.</li>
 * <li>A masked worshipper is spared one facehugger: the mask breaks instead. The next hug takes them. A new mask after
 * one Minecraft day if they live. The Chosen have no mask.</li>
 * <li>Trades in gold. Trading, and levelling a profession, earns yautja honor - slowly.</li>
 * <li>Every module optional: nothing here touches avp_alien or Gigeresque classes (tags are string keys; the hug hook
 * is a hook on vanilla's own startRiding, which recognises huggers by tag and id).</li>
 * </ul>
 */
public class WorshipperEntity extends PathfinderMob implements Merchant, NeutralMob, RangedAttackMob {

    // ------------------------------------------------------------------------------------------------ synced state

    private static final EntityDataAccessor<String> DATA_JOB = SynchedEntityData.defineId(
        WorshipperEntity.class,
        EntityDataSerializers.STRING
    );

    private static final EntityDataAccessor<Integer> DATA_LEVEL = SynchedEntityData.defineId(
        WorshipperEntity.class,
        EntityDataSerializers.INT
    );

    private static final EntityDataAccessor<Boolean> DATA_MASK_BROKEN = SynchedEntityData.defineId(
        WorshipperEntity.class,
        EntityDataSerializers.BOOLEAN
    );

    /** Attack clip stamp: (sequence << 3) | clip, so the same clip twice in a row still plays twice. */
    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(
        WorshipperEntity.class,
        EntityDataSerializers.BYTE
    );

    private static final EntityDataAccessor<Boolean> DATA_AIMING = SynchedEntityData.defineId(
        WorshipperEntity.class,
        EntityDataSerializers.BOOLEAN
    );

    public static final int CLIP_NONE = 0, CLIP_SWIPE = 1, CLIP_STAB = 2, CLIP_THROW = 3, CLIP_SWORD = 4;

    // ------------------------------------------------------------------------------------------------ tuning

    /**
     * Nov 26 - how far a jobless worshipper looks for a free workstation: 16 blocks across and 4 up or down (it was 8
     * and 2), the same fix as the avp_human colonist. Inside the follow range, so the walk check can reach it.
     */
    public static final int WORKSTATION_SEARCH_RADIUS = 16;

    public static final int WORKSTATION_SEARCH_HEIGHT = 4;

    /** How many of the nearest free stations one scan checks a walking path to - each check is a path search. */
    private static final int WORKSTATION_PATH_CHECKS = 4;

    /**
     * Nov 26 - who holds each workstation, per dimension: a claim stands while its holder is alive and loaded, however
     * far it wanders. Weak references, so an unloaded worshipper is never kept in memory by its claim.
     */
    private static final java.util.Map<net.minecraft.resources.ResourceKey<Level>, java.util.Map<BlockPos, java.lang.ref.WeakReference<WorshipperEntity>>> CLAIMS =
        new java.util.HashMap<>();

    public static final int BED_SEARCH_RADIUS = 16;

    /** [stated] a new mask "after a mc day". */
    public static final long MASK_REGROW_TICKS = 24000L;

    /** How far a worshipper's call for help reaches when a player strikes one. */
    public static final double ALERT_RADIUS = 32.0D;

    /** Like zombified piglins: the village stays angry for 30-59 seconds, then cools down. */
    private static final UniformInt ANGER_TIME = TimeUtil.rangeOfSeconds(30, 59);

    /** Chance that a warrior's spear / shield drops when it dies. [stated] warrior drops only. */
    public static final float WARRIOR_GEAR_DROP_CHANCE = 0.25F;

    private static final double RETURN_DISTANCE_SQR = 36.0D;

    private static final TagKey<EntityType<?>> XENOMORPHS = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("avp_alien", "aliens")
    );

    private static final TagKey<net.minecraft.world.level.block.Block> WORSHIPPER_BEDS =
        TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("avp_predator", "worshipper_beds"));

    // ------------------------------------------------------------------------------------------------ state

    private @Nullable BlockPos workstationPos;

    private @Nullable BlockPos bedPos;

    private @Nullable MerchantOffers offers;

    private @Nullable Player tradingPlayer;

    private int villagerXp;

    private long lastRestock;

    private long maskBrokenAt = -1L;

    /** 0 = iron sword, 1 = bow: what a non-warrior takes up when the village fights. */
    private int weaponKind;

    private int remainingAnger;

    private @Nullable UUID angerTarget;

    private int attackSequence;

    private int comboStep;

    private int jobScanCooldown;

    private int bedScanCooldown;

    private int workstationReturnCooldown;

    private int calmTicks;

    private boolean resting;

    // client
    private byte lastDispatchedAttack;

    private final WorshipperAnimationDispatcher animationDispatcher = new WorshipperAnimationDispatcher(this);

    public WorshipperEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        setCanPickUpLoot(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.5D)
            .add(Attributes.FOLLOW_RANGE, 24.0D)
            .add(Attributes.ATTACK_DAMAGE, 1.0D);
    }

    /** Warriors: tougher, with a little natural armour under the leather. */
    public static AttributeSupplier.Builder createWarriorAttributes() {
        return createAttributes().add(Attributes.MAX_HEALTH, 26.0D).add(Attributes.ARMOR, 4.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_JOB, WorshipperJob.NONE.id());
        builder.define(DATA_LEVEL, 1);
        builder.define(DATA_MASK_BROKEN, false);
        builder.define(DATA_ATTACK, (byte) 0);
        builder.define(DATA_AIMING, false);
    }

    // ------------------------------------------------------------------------------------------------ goals

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        // The Chosen do not fight: they run.
        goalSelector.addGoal(1, new PanicGoal(this, 0.75D) {

            @Override
            public boolean canUse() {
                return getJob() == WorshipperJob.CHOSEN && super.canUse();
            }
        });
        goalSelector.addGoal(2, new WorshipperGoals.SpearThrow(this));
        goalSelector.addGoal(3, new WorshipperGoals.Bow(this));
        goalSelector.addGoal(3, new WorshipperGoals.Melee(this));
        goalSelector.addGoal(4, new WorshipperGoals.Sleep(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.5D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this, WorshipperEntity.class).setAlertOthers(WorshipperEntity.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::isAngryAt));
        // [stated] defend the village from threats (warriors keep watch; the rest join when it comes to blows).
        // ⚠ Nov 8 perf - only warriors pick fights with mobs, so everyone else skips the search outright (it used to
        // run the
        // 48-block mob search about every 10 ticks per worshipper, then reject every result in isThreat).
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false, this::isThreat) {

            @Override
            public boolean canUse() {
                return getJob() == WorshipperJob.WARRIOR && super.canUse();
            }
        });
        targetSelector.addGoal(4, new ResetUniversalAngerTargetGoal<>(this, false));
    }

    /** A threat the village defends against: monsters (not creepers - nobody walks up to a creeper) and xenomorphs. */
    public boolean isThreat(LivingEntity entity) {
        if (getJob() != WorshipperJob.WARRIOR || entity instanceof WorshipperEntity) {
            return false;
        }

        // They serve the yautja; they never raise a hand against one.
        if (entity.getType().is(PredatorEntityTypeTags.PREDATORS)) {
            return false;
        }

        return entity.getType().is(XENOMORPHS) || entity instanceof Enemy && !(entity instanceof Creeper);
    }

    @Override
    public boolean canAttack(@NotNull LivingEntity target) {
        return getJob() != WorshipperJob.CHOSEN && !target.getType().is(PredatorEntityTypeTags.PREDATORS) && super.canAttack(target);
    }

    // ------------------------------------------------------------------------------------------------ job

    public WorshipperJob getJob() {
        return WorshipperJob.byId(entityData.get(DATA_JOB));
    }

    public int getVillagerLevel() {
        return entityData.get(DATA_LEVEL);
    }

    public boolean isWarrior() {
        return getJob() == WorshipperJob.WARRIOR;
    }

    /** Wearing an unbroken mask right now. */
    public boolean isMasked() {
        return getJob().masked() && !entityData.get(DATA_MASK_BROKEN);
    }

    public boolean isMaskBroken() {
        return entityData.get(DATA_MASK_BROKEN);
    }

    public boolean isAiming() {
        return entityData.get(DATA_AIMING);
    }

    public void setAiming(boolean aiming) {
        entityData.set(DATA_AIMING, aiming);
    }

    public boolean usesBow() {
        return !isWarrior() && weaponKind == 1;
    }

    public @Nullable BlockPos getBedPos() {
        return bedPos;
    }

    public boolean isResting() {
        return resting;
    }

    private void setJob(WorshipperJob job) {
        // A job change while someone trades (the workstation was broken mid-trade) closes their trade screen first: its
        // offers belong to the old job.
        if (job != getJob()) {
            closeTrading();
        }
        entityData.set(DATA_JOB, job.id());
        offers = null;
    }

    /** Closes the trade screen of whoever is trading with this worshipper, if anyone is. */
    private void closeTrading() {
        if (tradingPlayer instanceof ServerPlayer serverPlayer && serverPlayer.containerMenu instanceof MerchantMenu) {
            serverPlayer.closeContainer();
        }
        tradingPlayer = null;
    }

    @Override
    public void remove(@NotNull net.minecraft.world.entity.Entity.RemovalReason reason) {
        closeTrading();
        // Nov 26 - gone, even just unloaded: the station is free in the claim table until this worshipper loads again.
        if (!level().isClientSide) {
            releaseClaim();
        }
        super.remove(reason);
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(
        @NotNull ServerLevelAccessor level,
        @NotNull DifficultyInstance difficulty,
        @NotNull MobSpawnType spawnType,
        @Nullable SpawnGroupData spawnGroupData
    ) {
        var random = getRandom();
        weaponKind = random.nextInt(2);

        if (getType() == PredatorEntityTypes.WORSHIPPER_WARRIOR.get()) {
            setJob(WorshipperJob.WARRIOR);
            equipWarrior();
        } else if (random.nextFloat() < 0.1F) {
            // [stated] the Worshipper egg "occasionally" gives a Chosen.
            setJob(WorshipperJob.CHOSEN);
        }

        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    /** [stated] four warrior mixes: veritanium or xeno spear, with the leather oval or the war-painted drone shield. */
    private void equipWarrior() {
        var random = getRandom();
        var spear = random.nextBoolean() ? PredatorItems.VERITANIUM_SPEAR.get() : PredatorItems.XENO_SPEAR.get();
        var shield = random.nextBoolean() ? PredatorItems.WORSHIPPER_SHIELD.get() : PredatorItems.WAR_PAINTED_DRONE_SHIELD.get();
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(spear));
        setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(shield));
        setDropChance(EquipmentSlot.MAINHAND, WARRIOR_GEAR_DROP_CHANCE);
        setDropChance(EquipmentSlot.OFFHAND, WARRIOR_GEAR_DROP_CHANCE);
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // ------------------------------------------------------------------------------------------------ tick

    @Override
    public void tick() {
        super.tick();

        if (level() instanceof ServerLevel serverLevel) {
            if (--jobScanCooldown <= 0) {
                jobScanCooldown = 80 + getRandom().nextInt(40);
                updateJob(serverLevel);
            }

            // ⚠ The bed search walks a 33 x 7 x 33 box, so it runs rarely (every 10-15 s) and only while bedless; a
            // worshipper with a bed only re-checks that one block.
            if (--bedScanCooldown <= 0) {
                bedScanCooldown = bedPos == null ? 200 + getRandom().nextInt(100) : 100;
                updateBed(serverLevel);
            }

            tickMask(serverLevel);
            tickWeapon();

            if (!isSleepTime() && getTarget() == null) {
                tickReturnToWorkstation();
            }
        } else {
            dispatchAnimations();
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();

        if (level() instanceof ServerLevel serverLevel) {
            updatePersistentAnger(serverLevel, true);
        }
    }

    private void updateJob(ServerLevel level) {
        var job = getJob();

        // The Chosen never take a job; warriors are warriors.
        if (job == WorshipperJob.CHOSEN || job == WorshipperJob.WARRIOR) {
            return;
        }

        if (job.isProfession()) {
            if (workstationPos != null && !level.isLoaded(workstationPos)) {
                return;
            }

            var stillThere = workstationPos != null
                && WorshipperJob.forWorkstation(level.getBlockState(workstationPos)) == job
                && !isClaimedByAnother(level, workstationPos);

            if (stillThere) {
                // Re-taken after every load, so the claim stands however far this worshipper then wanders.
                claim(level, workstationPos);
                tryRestock(level);
                return;
            }

            releaseClaim();
            workstationPos = null;

            // Like a villager: once traded with, the profession is kept and the worshipper looks for a new station of
            // the
            // same kind; an untraded one goes back to being a plain worshipper.
            if (villagerXp == 0) {
                setJob(WorshipperJob.NONE);
            }
        }

        var found = findFreeWorkstation(level, getJob().isProfession() ? getJob() : null);

        if (found == null) {
            // Nothing free nearby (every station taken, or none built yet): look again much later, not every 5 s.
            jobScanCooldown = 300 + getRandom().nextInt(100);
        }

        if (found != null) {
            var newJob = WorshipperJob.forWorkstation(level.getBlockState(found));
            if (newJob != null) {
                workstationPos = found;
                claim(level, found);
                if (getJob() != newJob) {
                    setJob(newJob);
                    lastRestock = level.getGameTime();
                }
                celebrateStation(level, found);
            }
        }
    }

    /** Nov 26 - green sparkles over the worshipper and its station and a chime, as a villager shows taking a job. */
    private void celebrateStation(ServerLevel level, BlockPos station) {
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight() + 0.2D, getZ(), 8, 0.35D, 0.25D, 0.35D, 0.0D);
        level.sendParticles(
            ParticleTypes.HAPPY_VILLAGER,
            station.getX() + 0.5D,
            station.getY() + 1.1D,
            station.getZ() + 0.5D,
            6,
            0.3D,
            0.2D,
            0.3D,
            0.0D
        );
        level.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), getSoundSource(), 0.6F, 1.3F);
    }

    private void claim(ServerLevel level, BlockPos station) {
        CLAIMS.computeIfAbsent(level.dimension(), key -> new java.util.HashMap<>())
            .put(station.immutable(), new java.lang.ref.WeakReference<>(this));
    }

    /** Drops this worshipper's claim, if it still holds one. */
    private void releaseClaim() {
        if (workstationPos == null) {
            return;
        }
        var claims = CLAIMS.get(level().dimension());
        if (claims == null) {
            return;
        }
        var holder = claims.get(workstationPos);
        if (holder != null && (holder.get() == null || holder.get() == this)) {
            claims.remove(workstationPos);
        }
        if (claims.isEmpty()) {
            CLAIMS.remove(level().dimension());
        }
    }

    /** Whether another live, loaded worshipper holds this station through the claim table. */
    private boolean heldInTable(ServerLevel level, BlockPos pos) {
        var claims = CLAIMS.get(level.dimension());
        if (claims == null) {
            return false;
        }
        var reference = claims.get(pos);
        var holder = reference == null ? null : reference.get();
        if (holder == null || holder == this || holder.isRemoved() || !holder.isAlive() || !pos.equals(holder.workstationPos)) {
            if (reference != null && holder != this) {
                claims.remove(pos);
            }
            return false;
        }
        return true;
    }

    /**
     * Nov 26 - the NEAREST free workstation this worshipper can walk to: every free one in reach, sorted by distance,
     * the closest few checked for a walking path (one right beside it always counts). Before, the first found in scan
     * order was taken, even one behind a wall it could never reach.
     */
    private @Nullable BlockPos findFreeWorkstation(ServerLevel level, @Nullable WorshipperJob only) {
        var center = blockPosition();
        var r = WORKSTATION_SEARCH_RADIUS;
        var h = WORKSTATION_SEARCH_HEIGHT;
        var maxDistanceSqr = (double) (r * r + h * h);
        // Nov 8 perf - the stations other worshippers hold, from ONE entity search per scan (it was one per station
        // found).
        var claimed = claimedBy(level, new AABB(center).inflate(r + 32.0D, h + 8.0D, r + 32.0D), false);
        var cursor = new BlockPos.MutableBlockPos();
        var candidates = new java.util.LinkedHashSet<BlockPos>();

        for (var x = -r; x <= r; x++) {
            for (var z = -r; z <= r; z++) {
                // One chunk lookup per column, and never a chunk load (getChunkNow is null when it is not loaded).
                var chunk = level.getChunkSource().getChunkNow((center.getX() + x) >> 4, (center.getZ() + z) >> 4);

                if (chunk == null) {
                    continue;
                }

                for (var y = -h; y <= h; y++) {
                    cursor.set(center.getX() + x, center.getY() + y, center.getZ() + z);

                    if (cursor.distSqr(center) > maxDistanceSqr) {
                        continue;
                    }

                    var state = chunk.getBlockState(cursor);
                    var job = WorshipperJob.forWorkstation(state);

                    if (job == null || only != null && job != only) {
                        continue;
                    }

                    var claim = WorshipperJob.claimPos(cursor, state);

                    if (!claimed.contains(claim) && !heldInTable(level, claim)) {
                        candidates.add(claim.immutable());
                    }
                }
            }
        }

        if (candidates.isEmpty()) {
            return null;
        }

        var sorted = new java.util.ArrayList<>(candidates);
        sorted.sort(java.util.Comparator.comparingDouble(pos -> pos.distToCenterSqr(getX(), getY(), getZ())));

        var checked = 0;

        for (var pos : sorted) {
            // Right beside it: no path needed.
            if (pos.distToCenterSqr(getX(), getY(), getZ()) <= 6.25D) {
                return pos;
            }

            if (checked++ >= WORKSTATION_PATH_CHECKS) {
                break;
            }

            var path = getNavigation().createPath(pos, 1);

            if (path != null && path.canReach()) {
                return pos;
            }
        }

        return null;
    }

    /**
     * Nov 8 perf - every workstation (or bed) held by another living worshipper in {@code box}, from a single entity
     * search. The scans test their candidates against this set instead of searching once per candidate.
     */
    private java.util.Set<BlockPos> claimedBy(ServerLevel level, AABB box, boolean beds) {
        var claimed = new java.util.HashSet<BlockPos>();

        for (var other : level.getEntitiesOfClass(WorshipperEntity.class, box)) {
            var pos = beds ? other.bedPos : other.workstationPos;

            if (other != this && other.isAlive() && pos != null) {
                claimed.add(pos);
            }
        }

        return claimed;
    }

    private boolean isClaimedByAnother(ServerLevel level, BlockPos pos) {
        if (heldInTable(level, pos)) {
            return true;
        }

        // A worshipper nearby that holds it but has not re-taken its claim since loading.
        for (var other : level.getEntitiesOfClass(WorshipperEntity.class, new AABB(pos).inflate(32.0D, 8.0D, 32.0D))) {
            if (other != this && other.isAlive() && pos.equals(other.workstationPos)) {
                return true;
            }
        }

        return false;
    }

    private void tryRestock(ServerLevel level) {
        // Dec 4 - a worshipper saved in a structure file carries the build world's clock, which can be far ahead of a
        // new world's: one "restocked in the future" never restocked again. Counted from now instead.
        if (lastRestock > level.getGameTime()) {
            lastRestock = level.getGameTime();
        }

        // Twice a day, at the workstation - as vanilla villagers do.
        if (offers == null || workstationPos == null || level.getGameTime() - lastRestock < 12000L) {
            return;
        }

        if (distanceToSqr(workstationPos.getX() + 0.5D, workstationPos.getY() + 0.5D, workstationPos.getZ() + 0.5D) > RETURN_DISTANCE_SQR) {
            return;
        }

        lastRestock = level.getGameTime();
        for (var offer : offers) {
            offer.resetUses();
        }
    }

    private void tickReturnToWorkstation() {
        if (workstationPos == null || --workstationReturnCooldown > 0) {
            return;
        }

        workstationReturnCooldown = 60 + getRandom().nextInt(60);

        if (distanceToSqr(workstationPos.getX() + 0.5D, workstationPos.getY() + 0.5D, workstationPos.getZ() + 0.5D) > RETURN_DISTANCE_SQR) {
            getNavigation().moveTo(workstationPos.getX() + 0.5D, workstationPos.getY(), workstationPos.getZ() + 0.5D, 0.6D);
        }
    }

    // ------------------------------------------------------------------------------------------------ beds

    /** [stated] any bed counts as a bed for the tribe: vanilla beds and the worshipper furniture beds. */
    private static boolean isBed(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(BlockTags.BEDS) || state.is(WORSHIPPER_BEDS);
    }

    private static BlockPos bedClaimPos(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        if (
            state.getBlock() instanceof net.minecraft.world.level.block.BedBlock && state.getValue(
                net.minecraft.world.level.block.BedBlock.PART
            ) == net.minecraft.world.level.block.state.properties.BedPart.FOOT
        ) {
            return pos.relative(state.getValue(net.minecraft.world.level.block.BedBlock.FACING));
        }
        return WorshipperJob.claimPos(pos, state);
    }

    private void updateBed(ServerLevel level) {
        if (bedPos != null) {
            if (!level.isLoaded(bedPos)) {
                return;
            }
            if (!isBed(level.getBlockState(bedPos))) {
                bedPos = null;
            } else {
                return;
            }
        }

        var center = blockPosition();
        var cursor = new BlockPos.MutableBlockPos();
        // Nov 8 perf - one entity search per scan for the beds others hold, one chunk lookup per column, no chunk
        // loads.
        var claimed = claimedBy(level, new AABB(center).inflate(BED_SEARCH_RADIUS + 48.0D, 10.0D, BED_SEARCH_RADIUS + 48.0D), true);

        for (var x = -BED_SEARCH_RADIUS; x <= BED_SEARCH_RADIUS; x++) {
            for (var z = -BED_SEARCH_RADIUS; z <= BED_SEARCH_RADIUS; z++) {
                var chunk = level.getChunkSource().getChunkNow((center.getX() + x) >> 4, (center.getZ() + z) >> 4);

                if (chunk == null) {
                    continue;
                }

                for (var y = -3; y <= 3; y++) {
                    cursor.set(center.getX() + x, center.getY() + y, center.getZ() + z);
                    var state = chunk.getBlockState(cursor);
                    if (!isBed(state)) {
                        continue;
                    }
                    var claim = bedClaimPos(cursor, state);
                    if (!claimed.contains(claim)) {
                        bedPos = claim.immutable();
                        return;
                    }
                }
            }
        }

        // No free bed: look again in 30-45 s rather than every 10-15 s (spawn-egg worshippers often have none).
        bedScanCooldown = 600 + getRandom().nextInt(300);
    }

    public boolean isSleepTime() {
        var time = level().getDayTime() % 24000L;
        return time >= 12500L && time < 23500L;
    }

    /** Lies down on the bed: the sleeping pose, laid on the bed's top (any bed shape - no vanilla bed occupancy). */
    public void lieDown(BlockPos bed) {
        var shape = level().getBlockState(bed).getShape(level(), bed);
        var top = shape.isEmpty() ? 0.5D : shape.max(net.minecraft.core.Direction.Axis.Y);
        setPos(bed.getX() + 0.5D, bed.getY() + Math.min(top, 1.0D), bed.getZ() + 0.5D);
        setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        // Lie along the bed: a facing bed (vanilla beds, the furniture beds) sets the body yaw the renderer lays them
        // by.
        var state = level().getBlockState(bed);
        if (state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)) {
            var yaw = state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING).toYRot();
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
        }
        setPose(Pose.SLEEPING);
        resting = true;
    }

    /**
     * ⚠ The renderer lays a SLEEPING entity flat only when this is non-null. Vanilla answers it only for a real bed it
     * started sleeping in; a worshipper lies down by pose alone (the furniture beds are not BedBlocks, and vanilla's
     * own sleep would throw it straight back out of them), so it answers from its yaw, which lieDown set from the bed.
     * Read on the client too, where the pose and yaw are synced.
     */
    @Override
    public @Nullable net.minecraft.core.Direction getBedOrientation() {
        // Nov 9 - bound on the sacrificial altar (sleeping position on one - synced, so this holds on the client too):
        // no
        // orientation, so the renderer turns the body by its yaw, which SacrificeBinding set for any of eight
        // directions
        // and with the bed's head offset already applied. AzureLib lays a sleeper flat with or without one (its
        // applyRotations sleeping branch), so this loses nothing.
        if (
            getSleepingPos().map(
                pos -> level().getBlockState(pos).getBlock() instanceof com.predator.common.gameplay.wright.piece.SacrificialAltarBlock
            ).orElse(false)
        ) {
            return null;
        }

        var orientation = super.getBedOrientation();
        return orientation != null || !hasPose(Pose.SLEEPING) ? orientation : net.minecraft.core.Direction.fromYRot(getYRot());
    }

    public void getUp() {
        if (resting) {
            resting = false;
            setPose(Pose.STANDING);
            if (bedPos != null) {
                setPos(getX(), Math.ceil(getY()), getZ());
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ mask

    /**
     * A facehugger is latching on. [stated] "with a wooden mask on it breaks and they are spared getting hugged that
     * one time. if the hugger gets another chance it will get them." Called from the startRiding hook
     * (MixinEntity_WorshipperMaskHug).
     *
     * @return true if the mask took the hug (the hugger is thrown off and stunned for 2 seconds)
     */
    public boolean blockHug(Entity parasite) {
        if (level().isClientSide || !isMasked()) {
            return false;
        }

        entityData.set(DATA_MASK_BROKEN, true);
        maskBrokenAt = level().getGameTime();

        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STRIPPED_JUNGLE_LOG.defaultBlockState()),
                getX(),
                getEyeY(),
                getZ(),
                30,
                0.3D,
                0.3D,
                0.3D,
                0.15D
            );
            serverLevel.playSound(null, getX(), getEyeY(), getZ(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.NEUTRAL, 0.8F, 1.3F);
        }

        var away = parasite.position().subtract(position()).normalize();
        parasite.setDeltaMovement(away.x * 0.6D, 0.35D, away.z * 0.6D);
        parasite.hurtMarked = true;

        if (parasite instanceof LivingEntity living) {
            // The stun: 2 seconds where it cannot leap again.
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 9, false, false));
            living.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, 250, false, false));
        }

        return true;
    }

    private static final TagKey<EntityType<?>> PARASITES = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("avp_alien", "parasites")
    );

    /**
     * Fallback for the hug hook: if the avp_alien mixin did not apply (a remapping problem on some loader), a hugger
     * that reaches the vehicle stage is still turned away here by the mask - it is never added as a passenger and its
     * ride is undone. With the mixin working this is never reached (the mixin cancels before the ride starts).
     */
    @Override
    protected void addPassenger(@NotNull Entity passenger) {
        if (!level().isClientSide && isFacehugger(passenger) && blockHug(passenger)) {
            passenger.removeVehicle();
            return;
        }
        super.addPassenger(passenger);
    }

    /**
     * A facehugger from either mod: avp_alien's (its {@code parasites} tag) or Gigeresque's (its facehugger entity
     * types, matched by id so nothing from Gigeresque is loaded). Gigeresque's huggers reach a face by riding it, so
     * the mask takes their first hug here too.
     */
    /** From the startRiding hook: a facehugger latching on - the mask takes it if there is one. */
    public boolean tryBlockHug(Entity rider) {
        return isFacehugger(rider) && blockHug(rider);
    }

    private static boolean isFacehugger(Entity entity) {
        if (entity.getType().is(PARASITES)) {
            return true;
        }
        var key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return "gigeresque".equals(key.getNamespace()) && key.getPath().contains("facehugger");
    }

    private void tickMask(ServerLevel level) {
        // [stated] "after a mc day the villager gets a new mask if they arent dead" - from the world clock, so it also
        // counts while the chunk was unloaded.
        // Dec 4 - a mask "broken in the future" (a structure file's clock, see tryRestock) regrows a day from now.
        if (maskBrokenAt > level.getGameTime()) {
            maskBrokenAt = level.getGameTime();
        }

        if (isMaskBroken() && maskBrokenAt >= 0 && level.getGameTime() - maskBrokenAt >= MASK_REGROW_TICKS) {
            entityData.set(DATA_MASK_BROKEN, false);
            maskBrokenAt = -1L;
        }
    }

    // ------------------------------------------------------------------------------------------------ fighting

    /** Non-warriors take up their sword or bow only while the village fights, and put it away when calm. */
    private void tickWeapon() {
        if (isWarrior() || getJob() == WorshipperJob.CHOSEN) {
            return;
        }

        if (getTarget() != null) {
            calmTicks = 0;
            if (getMainHandItem().isEmpty()) {
                setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weaponKind == 1 ? Items.BOW : Items.IRON_SWORD));
                setDropChance(EquipmentSlot.MAINHAND, 0.0F);
            }
        } else if (!getMainHandItem().isEmpty() && ++calmTicks > 100) {
            setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        var hurt = super.hurt(source, amount);

        if (
            hurt && !level().isClientSide && source.getEntity() instanceof Player player && !player.isCreative() && !player.isSpectator()
                && !WorshipperArena.isArena(level(), blockPosition())
        ) {
            alertVillage(player);
        }

        return hurt;
    }

    /** [stated] attack a villager and "you will be targeted as aggressive": every worshipper in reach turns on you. */
    private void alertVillage(Player player) {
        for (var other : level().getEntitiesOfClass(WorshipperEntity.class, getBoundingBox().inflate(ALERT_RADIUS))) {
            if (other.getJob() == WorshipperJob.CHOSEN) {
                continue;
            }
            if (other.tradingPlayer == player) {
                other.closeTrading();
            }
            other.setPersistentAngerTarget(player.getUUID());
            other.startPersistentAngerTimer();
            other.setTarget(player);
        }
    }

    /** Game time this warrior last looked for a Metalsmith to hone its spear (throttled, see {@link #honeSpear}). */
    private long lastHoneCheck = Long.MIN_VALUE / 2;

    /**
     * Nov 8 - a village Metalsmith keeps the warriors' spears honed with flint (the approved design): before a swing, a
     * warrior with no edge looks for a Metalsmith within 48 blocks - at most once a minute, so a village without one
     * costs one entity search a minute per fighting warrior, never one a swing.
     */
    private void honeSpear() {
        var spear = getMainHandItem();

        if (spear.isEmpty() || com.predator.common.gameplay.workstation.sharpen.Sharpening.edgeOf(spear) != null) {
            return;
        }

        var now = level().getGameTime();

        if (now - lastHoneCheck < 1200L) {
            return;
        }

        lastHoneCheck = now;
        var smiths = level().getEntitiesOfClass(
            WorshipperEntity.class,
            getBoundingBox().inflate(48.0D),
            other -> other.isAlive() && other.getJob() == WorshipperJob.METALSMITH
        );

        if (!smiths.isEmpty()) {
            setItemSlot(
                net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                com.predator.common.gameplay.workstation.sharpen.Sharpening.hone(
                    spear,
                    com.predator.common.gameplay.workstation.sharpen.Sharpening.Edge.FLINT
                )
            );
        }
    }

    @Override
    public boolean doHurtTarget(@NotNull Entity target) {
        if (isWarrior()) {
            honeSpear();
        }

        var hit = super.doHurtTarget(target);

        if (hit) {
            // A mob's hit never wears its weapon in vanilla, so the edge is worn down here.
            com.predator.common.gameplay.workstation.sharpen.Sharpening.onHit(getMainHandItem());

            if (isWarrior()) {
                // [stated] the combi stick's combo: swipe, swipe, stab.
                comboStep = (comboStep + 1) % 3;
                stampAttack(comboStep == 0 ? CLIP_STAB : CLIP_SWIPE);
            } else {
                stampAttack(CLIP_SWORD);
            }
        }

        return hit;
    }

    /** Warriors throw their spear and keep it - a fresh spear that cannot be picked up, as the yautja's throw does. */
    public void throwSpear(LivingEntity target) {
        var held = getMainHandItem();

        if (!(held.getItem() instanceof SpearItem spear)) {
            return;
        }

        var projectile = new SpearProjectile(spear.kind(), level(), this, held.copyWithCount(1));
        var dx = target.getX() - getX();
        var dz = target.getZ() - getZ();
        var dy = target.getY(0.4D) - projectile.getY();
        var horizontal = Math.sqrt(dx * dx + dz * dz);
        projectile.shoot(dx, dy + horizontal * 0.15D, dz, 1.7F, 6.0F);
        projectile.pickup = AbstractArrow.Pickup.DISALLOWED;
        level().addFreshEntity(projectile);
        playSound(SoundEvents.TRIDENT_THROW.value(), 1.0F, 1.0F);
        stampAttack(CLIP_THROW);
    }

    @Override
    public void performRangedAttack(@NotNull LivingEntity target, float power) {
        var bow = getMainHandItem();
        var arrow = ProjectileUtil.getMobArrow(this, new ItemStack(Items.ARROW), power, bow.isEmpty() ? new ItemStack(Items.BOW) : bow);
        var dx = target.getX() - getX();
        var dy = target.getY(0.3333D) - arrow.getY();
        var dz = target.getZ() - getZ();
        var horizontal = Math.sqrt(dx * dx + dz * dz);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.shoot(dx, dy + horizontal * 0.2D, dz, 1.6F, 14 - level().getDifficulty().getId() * 4);
        playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F / (getRandom().nextFloat() * 0.4F + 0.8F));
        level().addFreshEntity(arrow);
    }

    private void stampAttack(int clip) {
        attackSequence = (attackSequence + 1) & 0x1F;
        entityData.set(DATA_ATTACK, (byte) ((attackSequence << 3) | clip));
    }

    // ------------------------------------------------------------------------------------------------ anger (neutral)

    @Override
    public int getRemainingPersistentAngerTime() {
        return remainingAnger;
    }

    @Override
    public void setRemainingPersistentAngerTime(int time) {
        remainingAnger = time;
    }

    @Override
    public @Nullable UUID getPersistentAngerTarget() {
        return angerTarget;
    }

    @Override
    public void setPersistentAngerTarget(@Nullable UUID target) {
        angerTarget = target;
    }

    @Override
    public void startPersistentAngerTimer() {
        setRemainingPersistentAngerTime(ANGER_TIME.sample(getRandom()));
    }

    // ------------------------------------------------------------------------------------------------ client animation

    public WorshipperAnimationDispatcher getAnimationDispatcher() {
        return animationDispatcher;
    }

    private void dispatchAnimations() {
        var moving = walkAnimation.speed() > 0.05F;

        if (isWarrior()) {
            if (moving)
                animationDispatcher.warriorWalk();
            else
                animationDispatcher.warriorIdle();
        } else {
            if (moving)
                animationDispatcher.walk();
            else
                animationDispatcher.idle();
        }

        animationDispatcher.aim(isAiming());

        var stamped = entityData.get(DATA_ATTACK);
        if (stamped != lastDispatchedAttack) {
            lastDispatchedAttack = stamped;
            animationDispatcher.attack(stamped & 0x7);
        }
    }

    // ------------------------------------------------------------------------------------------------ trading

    @Override
    protected @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        var job = getJob();

        if (!job.isProfession() || !isAlive() || resting || isAngryAt(player) || tradingPlayer != null && tradingPlayer != player) {
            return super.mobInteract(player, hand);
        }

        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (!(player instanceof ServerPlayer serverPlayer) || getOffers().isEmpty()) {
            return InteractionResult.CONSUME;
        }

        // ⚠ Set the trading player AFTER openMenu returns (the colonist's lesson): openMenu closes the previous menu,
        // which would clear a trading player set beforehand.
        serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, p) -> new MerchantMenu(id, inventory, this), getDisplayName()))
            .ifPresent(containerId -> {
                setTradingPlayer(serverPlayer);
                serverPlayer.connection.send(
                    new ClientboundMerchantOffersPacket(
                        containerId,
                        getOffers(),
                        getVillagerLevel(),
                        getVillagerXp(),
                        showProgressBar(),
                        canRestock()
                    )
                );
            });

        return InteractionResult.CONSUME;
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        this.tradingPlayer = player;
    }

    @Override
    public @Nullable Player getTradingPlayer() {
        // ⚠ Vanilla's MerchantMenu stays open while this returns the player (that is its whole stillValid check), so it
        // answers null once this worshipper is dead, gone or more than 8 blocks away - the screen then closes itself.
        if (tradingPlayer != null && (!isAlive() || isRemoved() || distanceToSqr(tradingPlayer) > 64.0D)) {
            return null;
        }
        return tradingPlayer;
    }

    @Override
    public @NotNull MerchantOffers getOffers() {
        if (offers == null) {
            offers = new MerchantOffers();
            offers.addAll(WorshipperTrades.offers(getJob(), 1, getVillagerLevel(), level() instanceof ServerLevel sl ? sl : null, this));
        }
        return offers;
    }

    @Override
    public void overrideOffers(@NotNull MerchantOffers offers) {
        this.offers = offers;
    }

    @Override
    public void notifyTrade(@NotNull MerchantOffer offer) {
        offer.increaseUses();
        villagerXp += offer.getXp();
        ambientSoundTime = -getAmbientSoundInterval();

        if (tradingPlayer instanceof ServerPlayer player) {
            WorshipperHonor.onTrade(player);
            // [stated] Dec 3 - a bucket paid in a trade comes back empty.
            WorshipperTrades.returnContainers(player, offer);
        }

        var level = getVillagerLevel();
        if (level < 5 && villagerXp >= WorshipperTrades.LEVEL_XP[level]) {
            entityData.set(DATA_LEVEL, level + 1);
            getOffers().addAll(
                WorshipperTrades.offers(getJob(), level + 1, level + 1, level() instanceof ServerLevel sl ? sl : null, this)
            );
            if (tradingPlayer instanceof ServerPlayer player) {
                WorshipperHonor.onLevelUp(player, level + 1);
            }
            playSound(SoundEvents.VILLAGER_CELEBRATE, 1.0F, 1.0F);
        }
    }

    @Override
    public void notifyTradeUpdated(@NotNull ItemStack stack) {}

    @Override
    public int getVillagerXp() {
        return villagerXp;
    }

    @Override
    public void overrideXp(int xp) {
        villagerXp = xp;
    }

    @Override
    public boolean showProgressBar() {
        return true;
    }

    @Override
    public @NotNull SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide;
    }

    @Override
    public boolean canRestock() {
        return getJob().isProfession();
    }

    @Override
    public void die(@NotNull DamageSource damageSource) {
        closeTrading();
        super.die(damageSource);
    }

    // ------------------------------------------------------------------------------------------------ sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return resting ? null : SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource damageSource) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    // ------------------------------------------------------------------------------------------------ save

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("WorshipperJob", getJob().id());
        tag.putInt("WorshipperLevel", getVillagerLevel());
        tag.putInt("WorshipperXp", villagerXp);
        tag.putLong("WorshipperLastRestock", lastRestock);
        tag.putLong("WorshipperMaskBrokenAt", maskBrokenAt);
        tag.putBoolean("WorshipperMaskBroken", isMaskBroken());
        tag.putInt("WorshipperWeapon", weaponKind);
        if (workstationPos != null)
            tag.putLong("WorshipperWorkstation", workstationPos.asLong());
        if (bedPos != null)
            tag.putLong("WorshipperBed", bedPos.asLong());
        // The offers are saved whole, as vanilla villagers save theirs: an enchanted piece or a drawn map must come
        // back
        // exactly as offered, not be rolled (or searched for) again on every load.
        if (offers != null) {
            MerchantOffers.CODEC.encodeStart(registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), offers)
                .resultOrPartial(error -> com.predator.Predator.LOGGER.warn("Worshipper offers not saved: {}", error))
                .ifPresent(saved -> tag.put("WorshipperOffers", saved));
        }
        addPersistentAngerSaveData(tag);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_JOB, WorshipperJob.byId(tag.getString("WorshipperJob")).id());
        entityData.set(DATA_LEVEL, Mth.clamp(tag.getInt("WorshipperLevel"), 1, 5));
        villagerXp = tag.getInt("WorshipperXp");
        lastRestock = tag.getLong("WorshipperLastRestock");
        maskBrokenAt = tag.contains("WorshipperMaskBrokenAt") ? tag.getLong("WorshipperMaskBrokenAt") : -1L;
        entityData.set(DATA_MASK_BROKEN, tag.getBoolean("WorshipperMaskBroken"));
        weaponKind = tag.getInt("WorshipperWeapon");
        workstationPos = tag.contains("WorshipperWorkstation") ? BlockPos.of(tag.getLong("WorshipperWorkstation")) : null;
        bedPos = tag.contains("WorshipperBed") ? BlockPos.of(tag.getLong("WorshipperBed")) : null;
        offers = null;
        if (tag.contains("WorshipperOffers")) {
            MerchantOffers.CODEC.parse(
                registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),
                tag.get("WorshipperOffers")
            )
                .resultOrPartial(error -> com.predator.Predator.LOGGER.warn("Worshipper offers not loaded: {}", error))
                .ifPresent(loaded -> offers = loaded);
            if (offers != null) {
                // [stated] Dec 3 - metalsmiths saved before the fix still hold the old, unpayable lava trade.
                WorshipperTrades.repairSavedOffers(offers);
            }
        }
        readPersistentAngerSaveData(level(), tag);
    }

    @Override
    protected @NotNull Component getTypeName() {
        var job = getJob();
        return job == WorshipperJob.NONE ? super.getTypeName() : Component.translatable("entity.avp_predator.worshipper." + job.id());
    }
}
