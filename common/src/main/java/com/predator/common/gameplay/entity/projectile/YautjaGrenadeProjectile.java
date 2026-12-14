package com.predator.common.gameplay.entity.projectile;

import com.predator.common.gameplay.hunt.FreezePatches;
import com.predator.common.gameplay.item.grenade.GrenadeKind;
import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.PredatorSoundEvents;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * A thrown yautja grenade (see {@link GrenadeKind}). Every kind but sticky goes off on the first block or mob it hits;
 * sticky catches on a block face or mob, beeps and goes off after {@link #STICKY_FUSE_TICKS}. A breach grenade (the
 * Hunter's) also removes blocks within {@link #BREACH_RADIUS} that the yautja's break blacklist protects, but never
 * truly unbreakable ones. {@code Projectile.onHit} never discards, so every ending path calls {@link #discard}.
 */
public class YautjaGrenadeProjectile extends ThrowableItemProjectile {

    /** TNT. */
    public static float EXPLOSIVE_POWER = 4.0F;

    /** Fire and freeze are half as strong. */
    public static float HALF_POWER = 2.0F;

    /** avp_human's irradiated grenade. */
    public static float IRRADIATED_POWER = 9.0F;

    /** Sticky: three seconds from catching to going off, the length of the timer beep. */
    public static int STICKY_FUSE_TICKS = 60;

    /** Radius of the fire patch and the ice patch. */
    public static int PATCH_RADIUS = 3;

    /** The ice lasts about ten seconds. */
    public static int ICE_TICKS = 200;

    /** The radiation cloud: radius and life (15 s, shrinking to nothing). */
    public static float CLOUD_RADIUS = 8.0F;

    public static int CLOUD_TICKS = 300;

    public static int BREACH_RADIUS = 2;

    /** A grenade that never lands goes off anyway after this. */
    public static int MAX_FLIGHT_TICKS = 200;

    private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(
        YautjaGrenadeProjectile.class,
        EntityDataSerializers.BOOLEAN
    );

    private GrenadeKind kind = GrenadeKind.EXPLOSIVE;

    private boolean breach;

    private int fuse = -1;

    private int stuckToId = -1;

    private Vec3 stuckOffset = Vec3.ZERO;

    public YautjaGrenadeProjectile(EntityType<? extends ThrowableItemProjectile> entityType, Level level) {
        super(entityType, level);
    }

    public YautjaGrenadeProjectile(Level level, LivingEntity thrower, GrenadeKind kind) {
        super(PredatorEntityTypes.YAUTJA_GRENADE.get(), thrower, level);
        this.kind = kind;
    }

    public void setBreach(boolean breach) {
        this.breach = breach;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STUCK, false);
    }

    @Override
    protected @NotNull Item getDefaultItem() {
        // kind is null on the first call: getDefaultItem runs from defineSynchedData inside the Entity constructor,
        // before the field initialiser. setItem replaces the item right after construction; this only has to not crash.
        if (kind == null) {
            return PredatorItems.PRED_GRENADE_EXPLOSIVE.get();
        }

        return switch (kind) {
            case FIRE -> PredatorItems.PRED_GRENADE_FIRE.get();
            case STICKY -> PredatorItems.PRED_GRENADE_STICKY.get();
            case FREEZE -> PredatorItems.PRED_GRENADE_FREEZE.get();
            case IRRADIATED -> PredatorItems.PRED_GRENADE_IRRADIATED.get();
            default -> PredatorItems.PRED_GRENADE_EXPLOSIVE.get();
        };
    }

    @Override
    public void tick() {
        if (entityData.get(STUCK)) {
            tickStuck();
            return;
        }

        super.tick();

        if (!level().isClientSide && tickCount > MAX_FLIGHT_TICKS) {
            detonate();
        }
    }

    /** Stuck: no flight, no gravity. Ride the mob it caught, count the fuse down, go off. */
    private void tickStuck() {
        setDeltaMovement(Vec3.ZERO);

        if (level().isClientSide) {
            if (tickCount % 4 == 0) {
                level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.15, getZ(), 0.0, 0.02, 0.0);
            }

            return;
        }

        if (stuckToId >= 0) {
            var host = level().getEntity(stuckToId);

            if (host != null && host.isAlive()) {
                setPos(host.position().add(stuckOffset));
            } else {
                // What it was stuck to is gone; it drops where it was and still goes off on time.
                stuckToId = -1;
            }
        }

        if (--fuse <= 0) {
            detonate();
        }
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult hit) {
        super.onHitBlock(hit);

        if (level().isClientSide || isRemoved()) {
            return;
        }

        if (kind == GrenadeKind.STICKY) {
            // Nudged just off the face it hit, so it sits on the surface rather than inside the block.
            var face = hit.getDirection();
            var at = hit.getLocation().add(face.getStepX() * 0.05, face.getStepY() * 0.05, face.getStepZ() * 0.05);

            stick(at, -1, Vec3.ZERO);
            return;
        }

        // Just off the face too, so the blast does not start inside the block it hit.
        var face = hit.getDirection();
        setPos(hit.getLocation().add(face.getStepX() * 0.05, face.getStepY() * 0.05, face.getStepZ() * 0.05));
        detonate();
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult hit) {
        super.onHitEntity(hit);

        if (level().isClientSide || isRemoved()) {
            return;
        }

        var target = hit.getEntity();
        // The hit runs before vanilla moves the grenade, so position() is still where this tick's flight began. An
        // entity hit's location is only the mob's feet, so the point where the flight met the mob is worked out here.
        var from = position();
        var at = target.getBoundingBox()
            .inflate(0.3D)
            .clip(from, from.add(getDeltaMovement()))
            .orElse(target.getBoundingBox().getCenter());

        if (kind == GrenadeKind.STICKY) {
            stick(at, target.getId(), at.subtract(target.position()));
            return;
        }

        setPos(at);
        detonate();
    }

    private void stick(Vec3 at, int hostId, Vec3 offset) {
        setPos(at);
        setDeltaMovement(Vec3.ZERO);
        setNoGravity(true);
        stuckToId = hostId;
        stuckOffset = offset;
        fuse = STICKY_FUSE_TICKS;
        entityData.set(STUCK, true);
        level().playSound(null, BlockPos.containing(at), PredatorSoundEvents.EXPLOSIVE_TIMER_BEEP.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    /** Goes off: the blast, then what the kind adds, then the breach if it is one. */
    private void detonate() {
        if (!(level() instanceof ServerLevel level) || isRemoved()) {
            return;
        }

        discard();

        var at = position();

        switch (kind) {
            case FIRE -> {
                // Fire is set whatever the block interaction, so it follows the same griefing rule (as a ghast's
                // fireball does).
                level.explode(this, at.x, at.y, at.z, HALF_POWER, mayGrief(level), blockInteraction(Level.ExplosionInteraction.TNT));
                firePatch(level, BlockPos.containing(at));
            }
            case FREEZE -> {
                // The blast hurts as cold (freeze damage credited to the thrower), not explosion damage, so it never
                // breaks a mob out of the ice it is about to be frozen in.
                var coldBlast = new net.minecraft.world.damagesource.DamageSource(
                    level.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(net.minecraft.world.damagesource.DamageTypes.FREEZE),
                    this,
                    getOwner()
                );
                level.explode(this, coldBlast, null, at.x, at.y, at.z, HALF_POWER, false, blockInteraction(Level.ExplosionInteraction.TNT));
                // The ice patch swaps blocks, so it follows the same griefing rule as the fire patch and the breach;
                // the cold blast and the freezing below still happen.
                if (mayGrief(level)) {
                    FreezePatches.freeze(level, BlockPos.containing(at), PATCH_RADIUS, ICE_TICKS);
                }

                // Everything caught that can be frozen solid is, at once and at any health, with avp_human's freeze
                // sound. The lingering ice patch keeps the ordinary 10% rule.
                for (var caught : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(PATCH_RADIUS + 1.0))) {
                    com.predator.common.gameplay.freeze.FreezeBridge.forceFreezeSolid(caught);
                }
            }
            case IRRADIATED -> {
                level.explode(this, at.x, at.y, at.z, IRRADIATED_POWER, blockInteraction(Level.ExplosionInteraction.BLOCK));
                radiationCloud(level, at);
            }
            default -> level.explode(this, at.x, at.y, at.z, EXPLOSIVE_POWER, blockInteraction(Level.ExplosionInteraction.TNT));
        }

        if (breach) {
            breach(level, BlockPos.containing(at));
        }
    }

    /**
     * A yautja's grenade (or any non-player's) follows mobGriefing: MOB checks the rule, so a server with mob griefing
     * off keeps its blocks. A player's grenade breaks blocks as given.
     */
    private Level.ExplosionInteraction blockInteraction(Level.ExplosionInteraction playerInteraction) {
        return getOwner() instanceof net.minecraft.world.entity.player.Player ? playerInteraction : Level.ExplosionInteraction.MOB;
    }

    /**
     * {@return whether this grenade may change blocks} (fire, breaching): always for a player's, by mobGriefing
     * otherwise.
     */
    private boolean mayGrief(ServerLevel level) {
        return getOwner() instanceof net.minecraft.world.entity.player.Player
            || level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
    }

    /** Ordinary fire, placed where fire can sit; it may spread like normal fire. */
    private void firePatch(ServerLevel level, BlockPos centre) {
        if (!mayGrief(level)) {
            return;
        }

        var random = level.getRandom();

        for (
            var pos : BlockPos.betweenClosed(centre.offset(-PATCH_RADIUS, -2, -PATCH_RADIUS), centre.offset(PATCH_RADIUS, 2, PATCH_RADIUS))
        ) {
            if (pos.distSqr(centre) > PATCH_RADIUS * PATCH_RADIUS || random.nextFloat() > 0.6F) {
                continue;
            }

            if (level.getBlockState(pos).isAir() && BaseFireBlock.canBePlacedAt(level, pos, net.minecraft.core.Direction.UP)) {
                level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
            }
        }
    }

    /**
     * avp_human's radiation cloud, looked up by id so there is no compile dependency; without avp_human it poisons
     * instead.
     */
    private void radiationCloud(ServerLevel level, Vec3 at) {
        var cloud = new AreaEffectCloud(level, at.x, at.y, at.z);

        cloud.setRadius(CLOUD_RADIUS);
        cloud.setDuration(CLOUD_TICKS);
        cloud.setRadiusPerTick(-CLOUD_RADIUS / CLOUD_TICKS);
        cloud.setParticle(ParticleTypes.ASH);

        if (getOwner() instanceof LivingEntity owner) {
            cloud.setOwner(owner);
        }

        var radiation = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.fromNamespaceAndPath("avp_human", "radiation"));

        if (radiation.isPresent()) {
            // Amplifier 1 for 2.5 minutes: the dose avp_human's own irradiated grenade cloud gives.
            cloud.addEffect(new MobEffectInstance(radiation.get(), 3000, 1));
        } else {
            cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
        }

        level.addFreshEntity(cloud);
    }

    /** The Hunter's wall breach: every blacklisted block near the blast goes, whatever its blast resistance. */
    private void breach(ServerLevel level, BlockPos centre) {
        if (!mayGrief(level)) {
            return;
        }

        for (
            var pos : BlockPos.betweenClosed(
                centre.offset(-BREACH_RADIUS, -BREACH_RADIUS, -BREACH_RADIUS),
                centre.offset(BREACH_RADIUS, BREACH_RADIUS, BREACH_RADIUS)
            )
        ) {
            if (pos.distSqr(centre) > BREACH_RADIUS * BREACH_RADIUS) {
                continue;
            }

            var state = level.getBlockState(pos);

            if (
                !state.isAir() && state.getDestroySpeed(level, pos) >= 0.0F
                    && com.predator.common.gameplay.entity.living.yautja.path.YautjaPathing.isBlacklisted(state)
            ) {
                level.destroyBlock(pos, true, this);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", kind.id());
        tag.putBoolean("Breach", breach);
        tag.putBoolean("Stuck", entityData.get(STUCK));
        tag.putInt("Fuse", fuse);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        kind = GrenadeKind.byId(tag.getString("Kind"));
        breach = tag.getBoolean("Breach");
        entityData.set(STUCK, tag.getBoolean("Stuck"));
        fuse = tag.contains("Fuse") ? tag.getInt("Fuse") : -1;

        // A grenade stuck to a mob is re-attached to nothing after a reload: it stays where it is and goes off on time.
        stuckToId = -1;
    }
}
