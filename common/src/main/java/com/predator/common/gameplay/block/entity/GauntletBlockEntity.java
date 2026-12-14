package com.predator.common.gameplay.block.entity;

import com.predator.common.gameplay.gauntlet.destruct.GauntletSelfDestruct;
import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/** The placed gauntlet's stack, synced to clients so the renderer draws the real thing, armed glow and all. */
public class GauntletBlockEntity extends BlockEntity implements com.blib.api.common.block.v1.StructurePlacedBlockEntity {

    private ItemStack gauntlet = ItemStack.EMPTY;

    /**
     * The glowing marker shown while it counts (GauntletBeacon). Saved, so a reload finds it rather than adding one.
     */
    private @org.jetbrains.annotations.Nullable java.util.UUID beacon;

    public GauntletBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.GAUNTLET.get(), pos, state);
    }

    public ItemStack getGauntlet() {
        return gauntlet;
    }

    /** Sets the stack on placement; an armed one starts counting here. */
    public void placeGauntlet(ItemStack stack) {
        this.gauntlet = stack.copy();

        if (level instanceof ServerLevel serverLevel) {
            GauntletSelfDestruct.startCountdown(serverLevel, gauntlet, Vec3.atCenterOf(worldPosition));
        }

        setChanged();
        sync();
    }

    /** Hands the stack over for pickup and forgets it, so the block's removal does not spill or destroy anything. */
    public ItemStack takeGauntlet() {
        var taken = gauntlet;

        gauntlet = ItemStack.EMPTY;
        setChanged();

        return taken;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GauntletBlockEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || entity.gauntlet.isEmpty()) {
            return;
        }

        var before = GauntletSelfDestruct.remainingSeconds(entity.gauntlet, level.getGameTime());

        GauntletSelfDestruct.observe(serverLevel, entity.gauntlet, Vec3.atCenterOf(pos), () -> {
            entity.gauntlet = ItemStack.EMPTY;
            level.removeBlock(pos, false);
        });

        if (!entity.gauntlet.isEmpty() && before != GauntletSelfDestruct.remainingSeconds(entity.gauntlet, level.getGameTime())) {
            entity.sync();
        }

        entity.tickBeacon(serverLevel, pos);
    }

    /**
     * Counting: keep the through-walls marker on it. Not counting (disarmed, rule off, or it has just gone off and the
     * block is about to vanish): take it away. Strays are swept once a second.
     */
    private void tickBeacon(ServerLevel level, BlockPos pos) {
        if (!gauntlet.isEmpty() && GauntletSelfDestruct.isCounting(gauntlet)) {
            // Xenomorphs nearby rush a counting gauntlet and smash it (avp_alien reads this list).
            var id = threatId();

            // The countdown id can change (re-armed) or vanish with the stack, so remember the id actually listed.
            if (listedAs != null && !listedAs.equals(id)) {
                com.blib.api.common.threat.v1.ThreatBeacons.unregister(level, listedAs);
            }

            com.blib.api.common.threat.v1.ThreatBeacons.register(level, id, threat);
            listedAs = id;
            var previous = beacon;
            beacon = com.predator.common.gameplay.gauntlet.destruct.GauntletBeacon.ensure(level, pos, gauntlet, beacon);

            if (!java.util.Objects.equals(previous, beacon)) {
                setChanged();
            }

            if (level.getGameTime() % 20 == 0) {
                com.predator.common.gameplay.gauntlet.destruct.GauntletBeacon.clearStrays(level, pos, beacon);
            }
        } else {
            unlist(level);

            if (beacon != null) {
                com.predator.common.gameplay.gauntlet.destruct.GauntletBeacon.remove(level, pos, beacon);
                beacon = null;
                setChanged();
            }
        }
    }

    /**
     * The block is gone - mined, picked up, blown up, gone off - or its chunk is unloading: the marker goes with it. A
     * reload puts a fresh one back on the next tick if it is still counting.
     */
    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel serverLevel) {
            unlist(serverLevel);
        }

        if (level instanceof ServerLevel serverLevel && beacon != null) {
            com.predator.common.gameplay.gauntlet.destruct.GauntletBeacon.remove(serverLevel, worldPosition, beacon);
            beacon = null;
        }

        super.setRemoved();
    }

    /** The id this gauntlet is currently listed under for xenomorphs; null when it is not listed. Not saved. */
    private java.util.UUID listedAs;

    private void unlist(ServerLevel level) {
        if (listedAs != null) {
            com.blib.api.common.threat.v1.ThreatBeacons.unregister(level, listedAs);
            listedAs = null;
        }
    }

    /** The id this gauntlet is listed under for xenomorphs: its countdown id, or its position. */
    private java.util.UUID threatId() {
        var id = gauntlet.isEmpty() ? null : GauntletSelfDestruct.id(gauntlet);
        return id != null ? id : new java.util.UUID(0x6761756eL, worldPosition.asLong());
    }

    /** What a xenomorph sees: this block while it counts. */
    private final com.blib.api.common.threat.v1.ThreatBeacons.Threat threat = new com.blib.api.common.threat.v1.ThreatBeacons.Threat() {

        @Override
        public Vec3 position() {
            return Vec3.atCenterOf(getBlockPos());
        }

        @Override
        public boolean isActive() {
            return !isRemoved() && !gauntlet.isEmpty() && GauntletSelfDestruct.isCounting(gauntlet);
        }

        @Override
        public void defuse(ServerLevel level, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.Entity by) {
            smash(level);
        }
    };

    /**
     * A xenomorph tore it off its spot: the countdown stops (defused, no blast) and the gauntlet drops as an item with
     * everything still in it. The block's own removal then finds nothing to spill.
     */
    public void smash(ServerLevel level) {
        if (gauntlet.isEmpty()) {
            return;
        }

        // Inactive entries are dropped from the list on the next search too; this just makes it immediate.
        unlist(level);
        var taken = takeGauntlet();
        GauntletSelfDestruct.forget(level, taken);
        level.removeBlock(worldPosition, false);
        level.playSound(
            null,
            worldPosition,
            net.minecraft.sounds.SoundEvents.ANVIL_BREAK,
            net.minecraft.sounds.SoundSource.BLOCKS,
            0.8F,
            1.4F
        );
        net.minecraft.world.Containers.dropItemStack(
            level,
            worldPosition.getX() + 0.5,
            worldPosition.getY() + 0.5,
            worldPosition.getZ() + 0.5,
            taken
        );
    }

    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);

        if (!gauntlet.isEmpty()) {
            tag.put("Gauntlet", gauntlet.save(registries));
        }

        if (beacon != null) {
            tag.putUUID("Beacon", beacon);
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        gauntlet = tag.contains("Gauntlet") ? ItemStack.parseOptional(registries, tag.getCompound("Gauntlet")) : ItemStack.EMPTY;
        beacon = tag.hasUUID("Beacon") ? tag.getUUID("Beacon") : null;
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * Placed by a structure: the saved beacon id belongs to the world the structure was built in and never matches, so
     * it is dropped; a new beacon is made when needed.
     */
    @Override
    public void onStructurePlaced(net.minecraft.world.level.block.Mirror mirror, net.minecraft.world.level.block.Rotation rotation) {
        beacon = null;
        setChanged();
    }
}
