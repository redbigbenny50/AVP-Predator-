package com.predator.common.gameplay.wright.piece;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * The skull resting on an Offering Altar and the day it was offered. On the next day (the clan's daily-limit day count)
 * it is consumed with soul fire and the altar is empty again.
 */
public class OfferingAltarBlockEntity extends BlockEntity {

    /** How often the day is checked while a skull rests here. */
    private static final int CHECK_TICKS = 100;

    private ItemStack offering = ItemStack.EMPTY;

    private long day;

    public OfferingAltarBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.OFFERING_ALTAR.get(), pos, state);
    }

    public ItemStack offering() {
        return offering;
    }

    public boolean holdsOffering() {
        return !offering.isEmpty();
    }

    /** Lays one skull on the altar, offered today. */
    public void place(ItemStack skull, long today) {
        offering = skull.copyWithCount(1);
        day = today;
        updated();
    }

    public static long today(Level level) {
        // The shared day clock, which keeps counting with the daylight cycle off.
        return level.getServer() != null
            ? com.predator.common.gameplay.hunt.HuntChallenges.today(level.getServer())
            : level.getDayTime() / 24000L;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OfferingAltarBlockEntity altar) {
        // "!=" rather than ">": after /time set to an earlier day the skull still goes.
        if (altar.offering.isEmpty() || level.getGameTime() % CHECK_TICKS != 0 || today(level) == altar.day) {
            return;
        }

        altar.offering = ItemStack.EMPTY;
        altar.updated();

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                ParticleTypes.SOUL_FIRE_FLAME,
                pos.getX() + 0.5,
                pos.getY() + 1.25,
                pos.getZ() + 0.5,
                16,
                0.15,
                0.15,
                0.15,
                0.01
            );
            serverLevel.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 8, 0.15, 0.1, 0.15, 0.01);
            level.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.0F, 0.6F);
        }
    }

    private void updated() {
        setChanged();

        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** The saved entry of an item from a mod that is not installed, kept until the slot is used. */
    private @org.jetbrains.annotations.Nullable net.minecraft.nbt.CompoundTag offeringUnread;

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);

        if (!offering.isEmpty()) {
            tag.put("offering", offering.save(registries));
            tag.putLong("day", day);
        } else if (offeringUnread != null) {
            tag.put("offering", offeringUnread.copy());
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        offering = tag.contains("offering") ? ItemStack.parseOptional(registries, tag.getCompound("offering")) : ItemStack.EMPTY;
        // An item whose mod is not installed reads as nothing: its saved entry is kept and written back while the
        // slot stays empty, so it returns if the mod does.
        offeringUnread = offering.isEmpty() && tag.contains("offering", net.minecraft.nbt.Tag.TAG_COMPOUND) && !tag.getCompound("offering")
            .isEmpty()
                ? tag.getCompound("offering").copy()
                : null;
        day = tag.getLong("day");
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        // The client only needs the skull, to draw it.
        var tag = new CompoundTag();

        if (!offering.isEmpty()) {
            tag.put("offering", offering.save(registries));
        }

        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
