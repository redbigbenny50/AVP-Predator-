package com.predator.common.gameplay.statue;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import com.predator.common.registry.init.PredatorDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 8 - a statue's origin: which replica its weapon was carved as. Synced to clients (the renderer picks the texture
 * from it) and carried back onto the dropped item, so a gold-weapon statue stays gold when moved.
 */
public class StatueBlockEntity extends BlockEntity {

    private StatueReplica replica = StatueReplica.IRON;

    public StatueBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.STATUE.get(), pos, state);
    }

    public StatueReplica replica() {
        return replica;
    }

    public void setReplica(StatueReplica replica) {
        this.replica = replica;
        setChanged();

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public StatueKind kind() {
        return getBlockState().getBlock() instanceof StatueBlock statue ? statue.kind() : StatueKind.GUARDIAN_STATUE;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("replica", replica.id());
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        replica = StatueReplica.byId(tag.getString("replica"));
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // The broken statue's item keeps its replica (vanilla's block-entity-to-item component path).
    @Override
    protected void collectImplicitComponents(DataComponentMap.@NotNull Builder components) {
        super.collectImplicitComponents(components);

        if (kind().replicas()) {
            components.set(PredatorDataComponents.STATUE_REPLICA.get(), replica.id());
        }
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.@NotNull DataComponentInput input) {
        super.applyImplicitComponents(input);
        replica = StatueReplica.byId(input.getOrDefault(PredatorDataComponents.STATUE_REPLICA.get(), replica.id()));
    }
}
