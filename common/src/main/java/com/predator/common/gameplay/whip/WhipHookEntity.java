package com.predator.common.gameplay.whip;

import com.predator.common.registry.init.PredatorEntityTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The grapple hook: flies out, bites, then holds while the pull runs. {@code ANCHORED_ENTITY} set means it has a mob
 * and the mob comes to you; unset means a block and you go to it. Extends {@code ThrowableItemProjectile}, not
 * {@code Projectile}, whose constructor is only accessible through NeoForge's access transformer and fails in
 * {@code :common}. No gravity; once anchored it holds still so the cord has something to draw to.
 */
public class WhipHookEntity extends ThrowableItemProjectile {

    private static final EntityDataAccessor<Boolean> ANCHORED =
        SynchedEntityData.defineId(WhipHookEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> ANCHORED_ENTITY =
        SynchedEntityData.defineId(WhipHookEntity.class, EntityDataSerializers.INT);

    /** Whether the hooked mob is too heavy to yank, so the player is reeled toward IT instead. */
    private static final EntityDataAccessor<Boolean> TOO_HEAVY =
        SynchedEntityData.defineId(WhipHookEntity.class, EntityDataSerializers.BOOLEAN);

    private ItemStack weapon = ItemStack.EMPTY;

    private Vec3 origin = Vec3.ZERO;

    public WhipHookEntity(EntityType<? extends WhipHookEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected @NotNull net.minecraft.world.item.Item getDefaultItem() {
        return com.predator.common.registry.init.item.PredatorItems.WHIP.get();
    }

    /** The hook flies flat: a thrown line, not a lobbed object. */
    @Override
    protected double getDefaultGravity() {
        return 0.0D;
    }

    public WhipHookEntity(Level level, LivingEntity owner, ItemStack weapon) {
        this(PredatorEntityTypes.WHIP_HOOK.get(), level);
        this.weapon = weapon.copy();
        setOwner(owner);
        setPos(WhipCord.openHandOrigin(owner));
        origin = position();
        shootFromRotation(owner, owner.getXRot(), owner.getYRot(), 0.0F, WhipTuning.HOOK_SPEED, 0.0F);
    }

    public boolean isAnchored() {
        return entityData.get(ANCHORED);
    }

    /** {@return the mob this hook has, or null if it is holding a block (or nothing yet)} */
    public @Nullable LivingEntity anchoredEntity() {
        var id = entityData.get(ANCHORED_ENTITY);

        return id != 0 && level().getEntity(id) instanceof LivingEntity living ? living : null;
    }

    @Override
    public void tick() {
        super.tick();

        var owner = getOwner();

        if (!(owner instanceof LivingEntity living) || !living.isAlive()) {
            if (!level().isClientSide) {
                discard();
            }

            return;
        }

        // A hook its owner's grapple no longer knows (one loaded back from a save, which keeps neither its anchor nor
        // where it was thrown from) would hang in the air for good: gone.
        if (!level().isClientSide && WhipGrapple.hookOf(living) != this) {
            discard();
            return;
        }

        // The client's own record, for the whip's "chain is out" model: the server's map is not on this side.
        if (level().isClientSide) {
            WhipGrapple.noteClientHook(living, this);
        }

        // Client-side the owner may not have resolved on the first tick; do not discard over it.
        if (isAnchored()) {
            var hooked = anchoredEntity();

            if (hooked != null) {
                if (!hooked.isAlive()) {
                    discard();
                    return;
                }

                // Ride the mob so the cord stays attached to it while it is dragged in.
                setPos(hooked.getX(), hooked.getY() + hooked.getBbHeight() * 0.5D, hooked.getZ());
            }

            setDeltaMovement(Vec3.ZERO);

            if (living.distanceToSqr(this) > WhipTuning.GRAPPLE_RANGE * WhipTuning.GRAPPLE_RANGE) {
                discard();
            }

            return;
        }

        // No hit scan or move here: super.tick() already does both. The range check is server-only: origin is set only
        // in the server constructor, so on the client it is (0,0,0) and the hook would be discarded on its first tick.
        if (!level().isClientSide && origin.distanceToSqr(position()) > WhipTuning.GRAPPLE_RANGE * WhipTuning.GRAPPLE_RANGE) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        if (level().isClientSide || !(result.getEntity() instanceof LivingEntity victim) || !(getOwner() instanceof LivingEntity owner)) {
            return;
        }

        var source = owner instanceof Player player
            ? level().damageSources().playerAttack(player)
            : level().damageSources().mobAttack(owner);
        var damage = WhipTuning.HOOK_DAMAGE;

        if (level() instanceof ServerLevel serverLevel) {
            damage += EnchantmentHelper.modifyDamage(serverLevel, weapon, victim, source, 0.0F);
            EnchantmentHelper.doPostAttackEffectsWithItemSource(serverLevel, victim, source, weapon);
        }

        victim.hurt(source, damage);
        anchorTo(victim);
        // Vanilla moves the hook by its velocity right after this hit; stopped here so it does not fly on past the mob.
        setDeltaMovement(Vec3.ZERO);
        sparks(position(), 10);
        level().playSound(null, blockPosition(), SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 0.9F, 1.2F);
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        if (level().isClientSide) {
            // The client stops too, so its copy does not fly on into the wall until the server's anchor arrives.
            setDeltaMovement(Vec3.ZERO);
            return;
        }

        setPos(Vec3.atCenterOf(result.getBlockPos()).add(Vec3.atLowerCornerOf(result.getDirection().getNormal()).scale(0.5D)));
        // Vanilla moves the hook by its velocity right after this hit. Without the stop it would sink up to a full
        // flight step into the wall (or through a thin one), and the reel would pull toward a point inside the block.
        setDeltaMovement(Vec3.ZERO);
        entityData.set(ANCHORED, true);
        entityData.set(ANCHORED_ENTITY, 0);
        sparks(position(), 8);
        // No bite sound: GRAPPLE_CHAIN_DEPLOY is already playing for the whole journey.
    }

    /**
     * Hooks a mob. One too heavy to drag (a queen, a harbinger) still holds the anchor, and the reel pulls you toward
     * it as if it were a block.
     */
    private void anchorTo(LivingEntity victim) {
        var resistance = victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);

        entityData.set(ANCHORED, true);
        entityData.set(ANCHORED_ENTITY, victim.getId());
        entityData.set(TOO_HEAVY, resistance >= WhipTuning.YANK_RESIST_THRESHOLD);
    }

    /** {@return whether the hooked mob is too heavy to yank, so the player is reeled in instead} */
    public boolean isTooHeavy() {
        return entityData.get(TOO_HEAVY);
    }

    private void sparks(Vec3 at, int count) {
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, count, 0.15, 0.15, 0.15, 0.1);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, count / 2, 0.1, 0.1, 0.1, 0.04);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        // Super first: ThrowableItemProjectile defines its own synched item value, and without it vanilla refuses to
        // build the entity.
        super.defineSynchedData(builder);

        builder.define(ANCHORED, false);
        builder.define(ANCHORED_ENTITY, 0);
        builder.define(TOO_HEAVY, false);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 16384.0D;
    }
}
