package com.predator.common.gameplay.block.entity;

import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.predator.common.property.PredatorProperties;
import com.predator.common.property.PredatorPropertyAccess;
import com.predator.common.registry.init.PredatorBlockEntityTypes;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The proximity mine's logic. Anything moving within the configured range (a sphere from the block centre) arms it,
 * except the owner, creative/spectator players, dropped items and XP orbs; projectiles count. Once armed it detonates
 * after {@link #FUSE_TICKS} whether or not the trigger is still there.
 * <p>
 * The owner (set from {@code setPlacedBy}, or {@link #setOwner} for a mob) never arms it and is spared the blast.
 * {@link #EXPLOSION_POWER} is TNT's 4.
 */
public class TripMineBlockEntity extends BlockEntity implements com.blib.api.common.block.v1.StructurePlacedBlockEntity {

    /** Ticks from trigger to detonation (three seconds). Non-final so it can be tuned in a hot-swap. */
    public static int FUSE_TICKS = 60;

    /** TNT. */
    public static float EXPLOSION_POWER = 4.0F;

    private boolean triggered;

    private int fuse;

    private @Nullable UUID owner;

    /** Placed by a mob (a yautja), not a player: its blast respects mobGriefing, and it expires. */
    private boolean ownerIsMob;

    /** Game time a mob-placed mine disarms itself at; 0 = never (every player mine). */
    private long expiresAt;

    public TripMineBlockEntity(BlockPos pos, BlockState blockState) {
        super(PredatorBlockEntityTypes.TRIP_MINE.get(), pos, blockState);
    }

    @SuppressWarnings("unused")
    public static void serverTick(Level level, BlockPos blockPos, BlockState blockState, TripMineBlockEntity mine) {
        if (level.isClientSide) {
            return;
        }

        // A mob's mine left untriggered for its lifetime is removed, dropping nothing, so an old hunt does not leave a
        // base
        // trapped for good. A lit fuse always finishes.
        if (!mine.triggered && mine.expiresAt > 0L && level.getGameTime() >= mine.expiresAt) {
            level.removeBlock(blockPos, false);

            return;
        }

        if (!mine.triggered) {
            // Every other tick, staggered by position so a field of mines doesn't all scan at once. Nothing crosses the
            // trigger range in one tick, and the fuse is seconds long.
            if (((level.getGameTime() + blockPos.asLong()) & 1L) == 0L && mine.anythingInRange(level, blockPos)) {
                mine.arm(level, blockPos);
            }

            return;
        }

        // Armed: the fuse runs whether or not the trigger is still in range.
        mine.fuse--;

        if (mine.fuse <= 0) {
            mine.detonate(level, blockPos);
        }
    }

    private boolean anythingInRange(Level level, BlockPos blockPos) {
        var range = PredatorPropertyAccess.INSTANCE.getOrThrow(PredatorProperties.Blocks.TripMine.RANGE);
        var centre = Vec3.atCenterOf(blockPos);
        var candidates = level.getEntities((Entity) null, new AABB(blockPos).inflate(range), this::isTrigger);

        for (var entity : candidates) {
            if (entity.position().closerThan(centre, range)) {
                return true;
            }
        }

        return false;
    }

    private boolean isTrigger(Entity entity) {
        if (!entity.isAlive() || isOwner(entity)) {
            return false;
        }

        if (entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
            return false;
        }

        // Decorations and markers never move, so they don't set it off ("anything that moves"): placed beside an armor
        // stand, a painting, an item frame, a lead knot on a fence or an end crystal, the mine fired at once. An arrow
        // stuck in a wall is the same. BlockAttachedEntity covers paintings, item frames and lead knots.
        if (
            entity instanceof net.minecraft.world.entity.decoration.BlockAttachedEntity
                || entity instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal
                || entity instanceof net.minecraft.world.entity.decoration.ArmorStand
                || entity instanceof net.minecraft.world.entity.Display
                || entity instanceof net.minecraft.world.entity.Marker
                || entity instanceof net.minecraft.world.entity.Interaction
                || (entity instanceof net.minecraft.world.entity.projectile.AbstractArrow
                    && entity.getX() == entity.xo && entity.getY() == entity.yo && entity.getZ() == entity.zo)
        ) {
            return false;
        }

        return !(entity instanceof Player player) || !BLibEntityPredicates.isInvulnerable(player);
    }

    private boolean isOwner(Entity entity) {
        return owner != null && owner.equals(entity.getUUID());
    }

    /**
     * Records who laid the mine. Called from {@code TripMineBlock.setPlacedBy}; a mob that lays one should call it too.
     */
    public void setOwner(@Nullable LivingEntity placer) {
        this.owner = placer == null ? null : placer.getUUID();
        this.ownerIsMob = placer != null && !(placer instanceof Player);
        setChanged();
    }

    /** A mob-placed mine disarms itself at {@code gameTime}. */
    public void setExpiresAt(long gameTime) {
        this.expiresAt = gameTime;
        setChanged();
    }

    public boolean isOwnedBy(LivingEntity entity) {
        return isOwner(entity);
    }

    /** Laid by a mob (a yautja). Such a mine never drops as an item: a yautja never runs out of them. */
    public boolean isMobMine() {
        return ownerIsMob;
    }

    private void arm(Level level, BlockPos blockPos) {
        triggered = true;
        fuse = FUSE_TICKS;
        setChanged();

        // The beep is 3.0 s long, timed so its final tone ends on FUSE_TICKS (60).
        level.playSound(null, blockPos, PredatorSoundEvents.EXPLOSIVE_TIMER_BEEP.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    private void detonate(Level level, BlockPos blockPos) {
        var centre = Vec3.atCenterOf(blockPos);

        // Remove the block first so the explosion cannot re-tick this entity or drop the mine as loot.
        level.removeBlock(blockPos, false);

        // The owner is spared the blast too: vanilla has no exclude list, but the damage calculator is asked per
        // entity.
        var spareOwner = new ExplosionDamageCalculator() {

            @Override
            public boolean shouldDamageEntity(@NotNull net.minecraft.world.level.Explosion explosion, @NotNull Entity entity) {
                return !isOwner(entity);
            }
        };

        // A mob's mine uses MOB interaction, which breaks nothing when mobGriefing is off; a player's mine stays TNT.
        var interaction = ownerIsMob ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.TNT;

        // The yautja laughs when someone dies to its mine. The blast has no source entity, so deaths are matched back
        // by
        // place and time.
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            com.predator.common.gameplay.entity.living.yautja.YautjaTaunts.recordMineBlast(serverLevel, centre, owner, ownerIsMob);
        }

        level.explode(null, null, spareOwner, centre.x, centre.y, centre.z, EXPLOSION_POWER, false, interaction);
    }

    public boolean isTriggered() {
        return triggered;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Triggered", triggered);
        tag.putInt("Fuse", fuse);

        if (owner != null) {
            tag.putUUID("Owner", owner);
        }

        tag.putBoolean("OwnerIsMob", ownerIsMob);
        tag.putLong("ExpiresAt", expiresAt);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        triggered = tag.getBoolean("Triggered");
        fuse = tag.getInt("Fuse");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        // Absent on older mines: they read as a player's and never expire.
        ownerIsMob = tag.getBoolean("OwnerIsMob");
        expiresAt = tag.getLong("ExpiresAt");
    }

    /**
     * Placed by a structure: the saved owner is whoever built the structure, so a structure's mine has no owner. It
     * also starts armed and idle: a countdown or a mob's expiry time saved in the template belongs to the world it was
     * saved in.
     */
    @Override
    public void onStructurePlaced(net.minecraft.world.level.block.Mirror mirror, net.minecraft.world.level.block.Rotation rotation) {
        owner = null;
        triggered = false;
        fuse = 0;
        ownerIsMob = false;
        expiresAt = 0;
        setChanged();
    }
}
