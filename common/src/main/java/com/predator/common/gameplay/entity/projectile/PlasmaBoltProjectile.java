package com.predator.common.gameplay.entity.projectile;

import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.caster.PlasmaCaster;
import com.predator.common.registry.init.PredatorEntityTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A plasma caster bolt: flat, fast and straight, hitting one thing and stopping. Every bolt shows an explosion's burst
 * and boom on impact, but only a hand caster (player) bolt really explodes on a block (see {@link #setExplosive}); the
 * yautja's never damages blocks or splashes, so it can keep firing while its owner is in melee.
 * <p>
 * Extends ThrowableProjectile because {@code Projectile}'s constructor is package-private in plain vanilla, which the
 * common module compiles against.
 */
public class PlasmaBoltProjectile extends ThrowableProjectile {

    private final PlasmaBoltAnimationDispatcher animationDispatcher = new PlasmaBoltAnimationDispatcher(this);

    private int life;

    /** Client-side edge guard so the looping clip is asked for once rather than every frame of flight. */
    private boolean dispatchedFireAnimation;

    public PlasmaBoltProjectile(EntityType<? extends PlasmaBoltProjectile> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
    }

    public PlasmaBoltProjectile(Level level, LivingEntity shooter) {
        this(PredatorEntityTypes.PLASMA_BOLT.get(), level);
        setOwner(shooter);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        // Nothing to sync: position and velocity come from the spawn packet, and every bolt looks the same.
    }

    /** Damage fixed by whoever fired it; below zero = the normal rule. Not saved: a bolt lives three seconds. */
    private float damageOverride = -1.0F;

    public void setDamageOverride(float damage) {
        this.damageOverride = damage;
    }

    /** The Wolf's caster: extra multiplier against xenomorphs of every alien mod. 1 = none. Not saved. */
    private float xenoBonus = 1.0F;

    public void setXenoBonus(float bonus) {
        this.xenoBonus = bonus;
    }

    /**
     * Mods whose every creature counts as a xenomorph for the Wolf's caster. Gigeresque counts through its
     * gigeresquealiens tag minus gigeresquemutants, read by tag so no compile dependency is needed.
     */
    private static final java.util.Set<String> XENO_MODS = java.util.Set.of("avp_alien", "ovomorphosis");

    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> GIGERESQUE_ALIENS = net.minecraft.tags.TagKey
        .create(
            net.minecraft.core.registries.Registries.ENTITY_TYPE,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gigeresque", "gigeresquealiens")
        );

    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> GIGERESQUE_MUTANTS = net.minecraft.tags.TagKey
        .create(
            net.minecraft.core.registries.Registries.ENTITY_TYPE,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gigeresque", "gigeresquemutants")
        );

    public static boolean isAnyModXenomorph(net.minecraft.world.entity.Entity entity) {
        net.minecraft.world.entity.EntityType<?> type = entity.getType();
        if (XENO_MODS.contains(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace())) {
            return true;
        }
        return type.is(GIGERESQUE_ALIENS) && !type.is(GIGERESQUE_MUTANTS);
    }

    /** The hand caster's Punch and Flame levels, carried by the bolt. Not saved (3-second life). */
    private int punchLevel;

    private int flameLevel;

    public void setEnchantments(int punchLevel, int flameLevel) {
        this.punchLevel = punchLevel;
        this.flameLevel = flameLevel;
    }

    /** Anything other than a player with max health (not current) under this dies in one hit. */
    public static final float ONE_SHOT_MAX_HEALTH = 30.0F;

    /** Damage multiplier against xenomorphs and bosses. */
    public static final float XENO_AND_BOSS_MULTIPLIER = 2.0F;

    /** Large enough to kill anything under the one-shot line through what is left of its armour. */
    private static final float ONE_SHOT_DAMAGE = 1.0E6F;

    /**
     * A xenomorph is any avp_alien creature. A boss is anything in the {@code c:bosses} tag, or the warden, elder
     * guardian, ender dragon or wither.
     */
    public static boolean isXenomorphOrBoss(net.minecraft.world.entity.Entity entity) {
        var type = entity.getType();
        if ("avp_alien".equals(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace())) {
            return true;
        }
        return type.is(BOSSES)
            || type == net.minecraft.world.entity.EntityType.WARDEN
            || type == net.minecraft.world.entity.EntityType.ELDER_GUARDIAN
            || type == net.minecraft.world.entity.EntityType.ENDER_DRAGON
            || type == net.minecraft.world.entity.EntityType.WITHER;
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> BOSSES = net.minecraft.tags.TagKey.create(
        net.minecraft.core.registries.Registries.ENTITY_TYPE,
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "bosses")
    );

    /**
     * A hand caster shot, which really explodes on a block. The yautja's shoulder caster bolts only get the look and
     * sound (see {@code boom}). Set by HandCasterItem when it fires; not saved.
     */
    private boolean explosive;

    /**
     * Blocks a siege bolt may still burn through (YautjaSiege): a yautja that cannot climb to prey above fires up
     * through the floor under them. Not saved; zero for ordinary bolts.
     */
    private int siegeBreaks;

    /** Makes this a siege bolt that burns through up to {@code blocks} breakable blocks before it stops. */
    public void setSiegeBreaks(int blocks) {
        this.siegeBreaks = Math.max(0, blocks);
    }

    public void setExplosive(boolean explosive) {
        this.explosive = explosive;
    }

    /** Three quarters of TNT's 4.0. */
    public static float HAND_CASTER_EXPLOSION_POWER = 3.0F;

    /** The look and sound of an explosion with none of its effect, so every hit lands with weight. */
    private void boom(ServerLevel level, Vec3 at) {
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.playSound(
            null,
            at.x,
            at.y,
            at.z,
            net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(),
            getSoundSource(),
            4.0F,
            (1.0F + (random.nextFloat() - random.nextFloat()) * 0.2F) * 0.7F
        );
    }

    public void launch(Vec3 direction, double speed) {
        var normalized = direction.normalize().scale(speed);

        setDeltaMovement(normalized);

        // Set the rotation directly: updateRotation() lerps only 20% toward the heading per call, so a short-lived
        // bolt would visibly face the wrong way.
        var horizontal = Math.sqrt(normalized.x * normalized.x + normalized.z * normalized.z);

        setYRot((float) (Mth.atan2(normalized.x, normalized.z) * Mth.RAD_TO_DEG));
        setXRot((float) (Mth.atan2(normalized.y, horizontal) * Mth.RAD_TO_DEG));

        this.yRotO = getYRot();
        this.xRotO = getXRot();
    }

    /** Zero gravity, not vanilla's 0.03: the bolt flies in a straight line. */
    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public void tick() {
        // The parent runs the hit sweep and calls onHit (the overrides below), then moves it. Its updateRotation() lerp
        // is harmless because launch() already set the true angle.
        super.tick();

        if (isRemoved()) {
            return;
        }

        if (level().isClientSide && !dispatchedFireAnimation) {
            dispatchedFireAnimation = true;
            animationDispatcher.fire();
        }

        if (level() instanceof ServerLevel serverLevel) {
            // Along the whole tick's flight, not just its end point, or the trail would be dotted.
            PlasmaCaster.spawnBoltTrailAlong(serverLevel, new Vec3(xo, yo, zo), position());
        }

        life++;

        if (life > PlasmaCaster.BOLT_LIFETIME_TICKS || !level().hasChunkAt(blockPosition())) {
            discard();
        }
    }

    /** A yautja's bolt never hits another yautja, so hunters sharing a fight do not shoot each other. */
    @Override
    protected boolean canHitEntity(@NotNull Entity entity) {
        // Only when the shooter is a yautja: a player's bolt hits yautja like anything else.
        var yautjaFriendlyFire = entity instanceof Yautja && getOwner() instanceof Yautja;

        return super.canHitEntity(entity) && !yautjaFriendlyFire && entity != getOwner();
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        super.onHitEntity(result);

        if (level().isClientSide) {
            return;
        }

        var owner = getOwner();
        var source = owner instanceof LivingEntity livingOwner
            ? damageSources().mobProjectile(this, livingOwner)
            : damageSources().magic();

        // Damage scales with the shooter's tier; falls back to the constant if the shooter is gone. The hand caster
        // sets its own, scaled by charge time (HandCasterItem).
        var damage = damageOverride >= 0.0F
            ? damageOverride
            : getOwner() instanceof Yautja yautja
                ? (float) (yautja.getTier().casterDamage(yautja.isHunter()) * yautja.championScale())
                : PlasmaCaster.BOLT_DAMAGE;

        // The dragon is hit through its body parts; the rules read the dragon itself.
        var struck = result.getEntity();
        var target = struck instanceof net.minecraft.world.entity.boss.EnderDragonPart part ? part.parentMob : struck;
        if (isXenomorphOrBoss(target)) {
            damage *= XENO_AND_BOSS_MULTIPLIER;
        }
        if (xenoBonus != 1.0F && isAnyModXenomorph(target)) {
            damage *= xenoBonus;
        }
        if (
            target instanceof LivingEntity living
                && !(target instanceof net.minecraft.world.entity.player.Player)
                && living.getMaxHealth() < ONE_SHOT_MAX_HEALTH
        ) {
            damage = ONE_SHOT_DAMAGE;
        }
        // Armour: MixinLivingEntity_PlasmaArmor (and Yautja's override) ignores most of it.

        var hurt = struck.hurt(source, damage);

        if (hurt && target instanceof LivingEntity living) {
            if (flameLevel > 0) {
                living.igniteForSeconds(5.0F);
            }
            if (punchLevel > 0) {
                // Like Punch on an arrow: 0.6 blocks of shove per level along the bolt's flight, a little lift.
                var push = getDeltaMovement().multiply(1.0D, 0.0D, 1.0D).normalize().scale(punchLevel * 0.6D);
                if (push.lengthSqr() > 0.0D) {
                    living.push(push.x, 0.1D, push.z);
                }
            }
        }

        if (level() instanceof ServerLevel serverLevel) {
            // An entity hit's location is only the mob's feet: the burst goes where the bolt's flight met the mob.
            var from = position();
            var at = struck.getBoundingBox()
                .inflate(0.3D)
                .clip(from, from.add(getDeltaMovement()))
                .orElse(struck.getBoundingBox().getCenter());

            PlasmaCaster.spawnImpact(serverLevel, at);

            // The explosion effect on every bolt that hits a mob; nothing extra is dealt and no block is touched.
            boom(serverLevel, at);
        }

        discard();
    }

    /**
     * {@return false, always: nothing deflects a plasma bolt} Overriding the method (not the tag) refuses every
     * deflection path (Breeze, wind charge, player, redirectable targets) without calling super, which would apply it.
     */
    @Override
    public boolean deflect(
        @NotNull ProjectileDeflection deflection,
        @Nullable Entity entity,
        @Nullable Entity owner,
        boolean fromAttack
    ) {
        return false;
    }

    /**
     * Whether a plasma bolt or arrow may burn away the leaves at {@code pos}: never with projectilesCanBreakBlocks off;
     * a player's only where that player could break them (not adventure mode, spawn protection or a land claim, asked
     * as a question so break listeners change nothing); anyone else's only with mobGriefing on. A fighting arena's
     * leaves are refused by the arena's own lock.
     */
    static boolean mayBurnLeaves(net.minecraft.world.level.Level level, @Nullable Entity owner, net.minecraft.core.BlockPos pos) {
        if (!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_PROJECTILESCANBREAKBLOCKS)) {
            return false;
        }

        if (owner instanceof net.minecraft.world.entity.player.Player player) {
            var state = level.getBlockState(pos);

            return player.mayBuild()
                && level.mayInteract(player, pos)
                && com.blib.api.common.block.v1.BlockBreakQuery.ask(
                    () -> com.predator.Predator.MOD.events().preBlockBreak().dispatcher().invoke(level, player, pos, state)
                );
        }

        return level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
    }

    /**
     * Stops on whatever it hits. Only a siege bolt breaks blocks, leaves burn away, and a hand caster bolt explodes.
     */
    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        if (!level().isClientSide) {
            var pos = result.getBlockPos();

            // A siege bolt burns through the floor under the prey and carries on, only where the yautja may break
            // blocks; the block drops, so nothing is deleted outright.
            if (siegeBreaks > 0 && com.predator.common.gameplay.entity.living.yautja.YautjaSiege.mayBreak(level(), pos)) {
                siegeBreaks--;
                level().destroyBlock(pos, true, getOwner());

                if (level() instanceof ServerLevel serverLevel) {
                    PlasmaCaster.spawnBoltTrail(serverLevel, Vec3.atCenterOf(pos));
                }

                return;
            }

            // The bolt burns through leaves and carries on, so it can reach prey in a canopy. No drops, or the caster
            // would be a sapling harvester. Only where the shooter may break the leaves (see mayBurnLeaves); otherwise
            // the leaves stop it like any block.
            if (level().getBlockState(pos).is(BlockTags.LEAVES) && mayBurnLeaves(level(), getOwner(), pos)) {
                level().destroyBlock(pos, false);

                if (level() instanceof ServerLevel serverLevel) {
                    PlasmaCaster.spawnBoltTrail(serverLevel, Vec3.atCenterOf(pos));
                }

                return;
            }

            // The hit runs before vanilla moves the bolt, so position() is still where this tick's flight began, up to
            // a full step short of the wall. Burst (and explode) just outside the face that was struck, so the blast
            // does not start inside the block.
            var face = result.getDirection();
            setPos(result.getLocation().add(face.getStepX() * 0.05D, face.getStepY() * 0.05D, face.getStepZ() * 0.05D));
            setDeltaMovement(Vec3.ZERO);

            PlasmaCaster.spawnImpact((ServerLevel) level(), position());

            // A hand caster bolt really explodes at 3/4 TNT (TNT mode, not mobGriefing), sparing its shooter.
            if (!explosive) {
                // The yautja's caster: the look and sound of an explosion only.
                boom((ServerLevel) level(), position());
            } else {
                var shooter = getOwner();
                var spareShooter = new net.minecraft.world.level.ExplosionDamageCalculator() {

                    @Override
                    public boolean shouldDamageEntity(@NotNull net.minecraft.world.level.Explosion explosion, @NotNull Entity entity) {
                        return entity != shooter;
                    }
                };

                level().explode(
                    this,
                    null,
                    spareShooter,
                    getX(),
                    getY(),
                    getZ(),
                    HAND_CASTER_EXPLOSION_POWER,
                    false,
                    net.minecraft.world.level.Level.ExplosionInteraction.TNT
                );
            }
        }

        discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096.0;
    }
}
