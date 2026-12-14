package com.predator.common.gameplay.entity.projectile;

import com.predator.common.gameplay.entity.living.yautja.YautjaTier;
import com.predator.common.registry.init.PredatorEntityTypes;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.NotNull;

/**
 * The thrown combi stick. It drops plain; a Loyalty-enchanted stick or spear returns like a trident, using code copied
 * from ThrownTrident since AbstractArrow has no return logic of its own.
 * <p>
 * A yautja throws a fresh stack and keeps its own, like vanilla's Drowned, so it can throw repeatedly.
 */
public class CombiStickProjectile extends AbstractArrow {

    /**
     * {@return whether the spear is embedded in a block} {@code inGround} is protected, so CombiStickRenderer reads it
     * here to pull the model back out of the ground.
     */
    public boolean isStuckInGround() {
        // Not while it is flying back: the returning spear keeps its inGround flag but is no longer in the block.
        return inGround && !isNoPhysics();
    }

    /**
     * The Loyalty level of the thrown stack, synced so the client flies the return too (ThrownTrident.ID_LOYALTY).
     * Defined here, so every SpearProjectile carries it as well.
     */
    private static final EntityDataAccessor<Byte> ID_LOYALTY = SynchedEntityData.defineId(
        CombiStickProjectile.class,
        EntityDataSerializers.BYTE
    );

    /** Counts the ticks of the flight home; the return sound plays on the first one. */
    private int returnTickCount;

    /** Above a trident's 8: a two-metre bladed shaft. */
    private static final float DAMAGE = 10.0F;

    public CombiStickProjectile(EntityType<? extends AbstractArrow> entityType, Level level) {
        super(entityType, level);
    }

    /** A thrown worshipper spear: its own entity type and thrown damage, the combi stick's flight and hit. */
    protected CombiStickProjectile(
        EntityType<? extends AbstractArrow> entityType,
        Level level,
        LivingEntity thrower,
        ItemStack stack,
        float damage
    ) {
        super(entityType, thrower, level, stack, null);
        setBaseDamage(YautjaTier.scaleThrown(thrower, damage));
        entityData.set(ID_LOYALTY, loyaltyOf(stack));
    }

    public CombiStickProjectile(Level level, LivingEntity thrower, ItemStack stack) {
        super(PredatorEntityTypes.COMBI_STICK.get(), thrower, level, stack, null);

        // Scaled by the thrower's tier (YautjaTier.scaleThrown); a player's throw is unchanged.
        setBaseDamage(YautjaTier.scaleThrown(thrower, DAMAGE));
        entityData.set(ID_LOYALTY, loyaltyOf(stack));
    }

    @Override
    protected void defineSynchedData(@NotNull SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ID_LOYALTY, (byte) 0);
    }

    /** ThrownTrident.getLoyaltyFromItem: the enchantment is only readable on the server, which then syncs the level. */
    private byte loyaltyOf(ItemStack stack) {
        return level() instanceof ServerLevel serverLevel
            ? (byte) Mth.clamp(EnchantmentHelper.getTridentReturnToOwnerAcceleration(serverLevel, stack, this), 0, 127)
            : 0;
    }

    /**
     * The flight home, as in ThrownTrident.tick. Once it has hit a mob or sat in a block for more than 4 ticks, a
     * Loyalty spear drops its physics and flies toward its thrower's eyes, faster per level. If the thrower is dead,
     * gone or spectating it drops as an item. A yautja's unenchanted spear never returns.
     */
    @Override
    public void tick() {
        if (inGroundTime > 4) {
            dealtDamage = true;
        }

        var owner = getOwner();
        int loyalty = entityData.get(ID_LOYALTY);

        if (loyalty > 0 && (dealtDamage || isNoPhysics()) && owner != null) {
            if (!isAcceptableReturnOwner()) {
                if (!level().isClientSide && pickup == AbstractArrow.Pickup.ALLOWED) {
                    spawnAtLocation(getPickupItem(), 0.1F);
                }

                discard();
            } else {
                setNoPhysics(true);

                var toOwner = owner.getEyePosition().subtract(position());

                setPosRaw(getX(), getY() + toOwner.y * 0.015D * loyalty, getZ());

                if (level().isClientSide) {
                    yOld = getY();
                }

                setDeltaMovement(getDeltaMovement().scale(0.95D).add(toOwner.normalize().scale(0.05D * loyalty)));

                if (returnTickCount == 0) {
                    playSound(SoundEvents.TRIDENT_RETURN, 10.0F, 1.0F);
                }

                returnTickCount++;
            }
        }

        super.tick();
    }

    /** ThrownTrident.isAcceptibleReturnOwner. */
    private boolean isAcceptableReturnOwner() {
        var owner = getOwner();

        if (owner == null || !owner.isAlive()) {
            return false;
        }

        return !(owner instanceof ServerPlayer) || !owner.isSpectator();
    }

    /** Only its thrower can touch it, or a returning spear is stopped by any player it flies through. */
    @Override
    public void playerTouch(@NotNull Player player) {
        if (ownedBy(player) || getOwner() == null) {
            super.playerTouch(player);
        }
    }

    /** A Loyalty spear that can be picked up never times out in the ground; it is on its way back. */
    @Override
    protected void tickDespawn() {
        int loyalty = entityData.get(ID_LOYALTY);

        if (pickup != AbstractArrow.Pickup.ALLOWED || loyalty <= 0) {
            super.tickDespawn();
        }
    }

    /**
     * The fallback pickup stack. Normally AbstractArrow keeps the stack it was thrown with, enchantments and all.
     */
    @Override
    protected @NotNull ItemStack getDefaultPickupItem() {
        return new ItemStack(PredatorItems.COMBI_STICK.get());
    }

    @Override
    protected @NotNull SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.TRIDENT_HIT_GROUND;
    }

    /** Only the thrower can pick it up, so a yautja's thrown spears cannot be farmed. */
    @Override
    protected boolean tryPickup(@NotNull Player player) {
        // A creative thrower keeps the held stack, so collecting the thrown one would duplicate it: discard it.
        if (player.getAbilities().instabuild) {
            discard();

            return false;
        }

        if (getOwner() != player) {
            return false;
        }

        // The second half is ThrownTrident.tryPickup: a spear flying home is caught by its owner as it arrives.
        return super.tryPickup(player) || isNoPhysics() && ownedBy(player) && player.getInventory().add(getPickupItem());
    }

    /**
     * Set once the spear has hit something; like a trident it then bounces off and cannot hit again until picked up.
     */
    private boolean dealtDamage;

    /**
     * The thrown stick or spear is the weapon, as in ThrownTrident.getWeaponItem. Every constructor passes a null
     * "fired from" weapon, and onHitEntity hands this to EnchantmentHelper.modifyDamage, which crashes on null.
     */
    @Override
    public @NotNull ItemStack getWeaponItem() {
        return getPickupItemStackOrigin();
    }

    /**
     * Copy of ThrownTrident.onHitEntity with the spear's own damage: deals damage, then bounces back and falls to be
     * picked up. AbstractArrow's version would discard it after a hit.
     */
    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        var entity = result.getEntity();
        var owner = getOwner();
        var source = damageSources().trident(this, owner == null ? this : owner);
        var damage = (float) getBaseDamage();

        if (level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            damage = net.minecraft.world.item.enchantment.EnchantmentHelper.modifyDamage(
                serverLevel,
                getWeaponItem(),
                entity,
                source,
                damage
            );
        }

        dealtDamage = true;

        if (entity.hurt(source, damage)) {
            if (entity.getType() == net.minecraft.world.entity.EntityType.ENDERMAN) {
                return;
            }

            if (level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                net.minecraft.world.item.enchantment.EnchantmentHelper.doPostAttackEffectsWithItemSource(
                    serverLevel,
                    entity,
                    source,
                    getWeaponItem()
                );
                // A thrown hit gets the Metalsmith's edge bonus above, so it wears the edge like a melee hit does.
                // getWeaponItem is the stack that is picked back up, so the wear stays on the spear.
                com.predator.common.gameplay.workstation.sharpen.Sharpening.onHit(getWeaponItem());
            }

            if (entity instanceof LivingEntity living) {
                doKnockback(living, source);
                doPostHurtEffects(living);
            }
        }

        // Bounce back off the target and fall - it stays in the world to be picked up.
        setDeltaMovement(getDeltaMovement().multiply(-0.01D, -0.1D, -0.01D));
        playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
    }

    /** Once it has hit something it cannot hit again; it is falling, not flying. Same as the trident. */
    @Override
    protected @org.jetbrains.annotations.Nullable EntityHitResult findHitEntity(
        @NotNull net.minecraft.world.phys.Vec3 startVec,
        @NotNull net.minecraft.world.phys.Vec3 endVec
    ) {
        return dealtDamage ? null : super.findHitEntity(startVec, endVec);
    }

    @Override
    public void addAdditionalSaveData(@NotNull net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("DealtDamage", dealtDamage);
    }

    @Override
    public void readAdditionalSaveData(@NotNull net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        dealtDamage = tag.getBoolean("DealtDamage");
        entityData.set(ID_LOYALTY, loyaltyOf(getPickupItemStackOrigin()));
    }

}
