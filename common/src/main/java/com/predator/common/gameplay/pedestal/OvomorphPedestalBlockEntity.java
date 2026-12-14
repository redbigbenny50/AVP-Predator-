package com.predator.common.gameplay.pedestal;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import com.predator.compatibility.avp_alien.AVPAlien;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The ovomorph pedestal's centre: the egg inside and how far it is open. Opening is a 48-tick timeline (lid lifts,
 * halves slide, lift rises) that runs backwards when unpowered; at 48 the egg is released untied on top. The egg is
 * held as saved entity data, moved only by {@code PedestalEggs} with avp_alien installed. Clients run the timeline
 * between syncs; the tick idles when fully open or shut.
 */
public class OvomorphPedestalBlockEntity extends BlockEntity {

    /** Ticks: the lid has lifted over the trim, the halves have slid apart, the lift has reached the top. */
    public static final int LID_LIFTED = 5;

    public static final int LID_OPEN = 20;

    public static final int FULLY_OPEN = 48;

    /** How far each part moves, in model pixels. */
    public static final float LID_LIFT_PX = 1.0F;

    public static final float LID_SLIDE_PX = 8.1F;

    public static final float LIFT_RISE_PX = 15.4F;

    /** The lift's top at rest, in pixels above the block's bottom (it rests 0.4 px into the floor, the egg on top). */
    public static final float LIFT_TOP_AT_REST_PX = 0.6F;

    private int progress;

    private int previousProgress;

    private boolean powered;

    private @Nullable CompoundTag egg;

    /** Client only: the egg built from {@link #egg} for drawing on the lift, rebuilt when the egg changes. */
    private @Nullable Entity displayEgg;

    public OvomorphPedestalBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.OVOMORPH_PEDESTAL.get(), pos, state);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // State
    // ---------------------------------------------------------------------------------------------------------------

    /**
     * Whether an egg is inside.
     *
     * @return true if holding an egg
     */
    public boolean hasEgg() {
        return egg != null;
    }

    /**
     * Whether it is fully shut and still - the only time an egg may be put in.
     *
     * @return true if closed
     */
    public boolean isClosed() {
        return progress == 0 && !powered;
    }

    /**
     * Puts an egg's saved data inside. Called by {@code PedestalEggs} once the egg has been taken out of the world.
     *
     * @param eggData the egg, saved with its id
     */
    public void storeEgg(CompoundTag eggData) {
        egg = eggData;
        changed();
    }

    /**
     * Sets whether the centre block is powered: powered opens it, unpowered closes it.
     *
     * @param signal whether it has a redstone signal
     */
    public void setPowered(boolean signal) {
        if (signal == powered) {
            return;
        }

        powered = signal;
        changed();
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Tick
    // ---------------------------------------------------------------------------------------------------------------

    /** Both sides: steps the opening towards open (powered) or shut, and on the server releases the egg at the top. */
    public void tick() {
        previousProgress = progress;
        var target = powered ? FULLY_OPEN : 0;

        if (progress == target) {
            if (powered && egg != null && level instanceof ServerLevel serverLevel) {
                releaseEgg(serverLevel);
            }

            return;
        }

        var before = progress;
        progress += powered ? 1 : -1;

        if (level instanceof ServerLevel serverLevel) {
            sounds(serverLevel, before, progress);
            setChanged();

            if (progress == FULLY_OPEN && egg != null) {
                releaseEgg(serverLevel);
            }
        }
    }

    /** The stone lid grinds as it starts to move; the lift rumbles as it starts up or down. */
    private void sounds(ServerLevel serverLevel, int before, int after) {
        var opening = after > before;

        if ((opening && before == 0) || (!opening && before == LID_OPEN)) {
            serverLevel.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.7F, 0.5F);
        }

        if ((opening && before == LID_OPEN) || (!opening && before == FULLY_OPEN)) {
            serverLevel.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5F, 0.6F);
        }
    }

    private void releaseEgg(ServerLevel serverLevel) {
        // Without avp_alien no egg can have been put in; a world where it was removed since keeps the data, untouched.
        if (egg == null || !AVPAlien.MOD.isLoaded()) {
            return;
        }

        // One attempt: the possible failures are permanent (and logged), so the data is let go rather than retried.
        com.predator.compatibility.avp_alien.PedestalEggs.release(serverLevel, worldPosition, egg, true);
        egg = null;
        changed();
    }

    /**
     * The pedestal is being broken: the egg comes out where it stood, still tied.
     *
     * @param serverLevel the level
     */
    public void ejectEgg(ServerLevel serverLevel) {
        if (egg != null && AVPAlien.MOD.isLoaded()) {
            com.predator.compatibility.avp_alien.PedestalEggs.release(serverLevel, worldPosition, egg, false);
            egg = null;
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Animation, read by the renderer
    // ---------------------------------------------------------------------------------------------------------------

    /**
     * How far through the 48-tick opening it is, between ticks.
     *
     * @param partialTick the frame's partial tick
     * @return 0 (shut) to 48 (fully open)
     */
    public float progress(float partialTick) {
        return previousProgress + (progress - previousProgress) * partialTick;
    }

    /**
     * How far the lid has lifted, in pixels.
     *
     * @param progress the progress, 0-48
     * @return 0-1
     */
    public static float lidLift(float progress) {
        return LID_LIFT_PX * clamp(progress / LID_LIFTED);
    }

    /**
     * How far each lid half has slid out, in pixels.
     *
     * @param progress the progress, 0-48
     * @return 0-8.1
     */
    public static float lidSlide(float progress) {
        return LID_SLIDE_PX * clamp((progress - LID_LIFTED) / (LID_OPEN - LID_LIFTED));
    }

    /**
     * How far the lift has risen, in pixels.
     *
     * @param progress the progress, 0-48
     * @return 0-15.4
     */
    public static float liftRise(float progress) {
        return LIFT_RISE_PX * clamp((progress - LID_OPEN) / (FULLY_OPEN - LID_OPEN));
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    /**
     * Client: the egg to draw on the lift, built once from its saved data; null when empty.
     *
     * @return the display egg, or null
     */
    public @Nullable Entity displayEgg() {
        if (egg == null || level == null) {
            displayEgg = null;
            return null;
        }

        if (displayEgg == null) {
            displayEgg = net.minecraft.world.entity.EntityType.create(egg, level).orElse(null);
        }

        if (displayEgg != null) {
            pinFacing(displayEgg);
        }

        return displayEgg;
    }

    /**
     * Pins every facing, previous and current, to the egg's saved facing. The display egg is never ticked, so otherwise
     * the renderer's blend from previous (0) to current would spin it.
     */
    private static void pinFacing(Entity entity) {
        var yaw = entity.getYRot();
        entity.yRotO = yaw;
        entity.setXRot(0.0F);
        entity.xRotO = 0.0F;

        if (entity instanceof net.minecraft.world.entity.LivingEntity living) {
            living.yBodyRot = yaw;
            living.yBodyRotO = yaw;
            living.yHeadRot = yaw;
            living.yHeadRotO = yaw;
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Save and sync
    // ---------------------------------------------------------------------------------------------------------------

    private void changed() {
        setChanged();

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * An egg still inside when the pedestal is broken without avp_alien (it can't be released then) rides on the
     * dropped pedestal and goes back in when it is placed, instead of being deleted.
     */
    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.@NotNull Builder components) {
        super.collectImplicitComponents(components);
        // Only without avp_alien: with it, breaking releases the egg into the world, and carrying it on the drop as
        // well made a second egg (and a second cord) when the pedestal was placed and opened.
        if (egg != null && !AVPAlien.MOD.isLoaded()) {
            var data = new CompoundTag();
            data.put("PedestalEgg", egg.copy());
            components.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(data));
        }
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.@NotNull DataComponentInput input) {
        super.applyImplicitComponents(input);
        var data = input.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (data != null && data.contains("PedestalEgg")) {
            egg = data.copyTag().getCompound("PedestalEgg");
            displayEgg = null;
        }
    }

    @Override
    public void removeComponentsFromTag(@NotNull CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("PedestalEgg");
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("progress", progress);
        tag.putBoolean("powered", powered);

        if (egg != null) {
            tag.put("egg", egg);
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        progress = Math.max(0, Math.min(FULLY_OPEN, tag.getInt("progress")));
        previousProgress = progress;
        powered = tag.getBoolean("powered");
        var newEgg = tag.contains("egg") ? tag.getCompound("egg") : null;

        if (newEgg == null || !newEgg.equals(egg)) {
            displayEgg = null;
        }

        egg = newEgg;
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
