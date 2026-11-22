package com.predator.common.gameplay.wright.piece;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The sarcophagus: stone storage (27 slots) whose lid slides open. [stated] Nov 10 - "i didnt know the sorchophogus was
 * storage it should open with a sliding lid and grinding stone noise effect", the lid sliding "Sideways, partly off one
 * edge" to the "Vanilla grindstone sound, pitched low"; and "the sorcoughogus just be a stone storage thing" - binding
 * and diagonal placement belong to the {@link SacrificialAltarBlock}.
 * <p>
 * The lid is not in the block's baked models: {@code SarcophagusLidRenderer} draws it from the first block, so it can
 * slide. Its openness comes from the storage block entity, which counts who has the sarcophagus open the way a vanilla
 * chest does - see {@link WrightStorageBlockEntity}. This class adds what that needs from the block: the client ticker
 * that eases the lid, the scheduled re-check of who still has it open, and forwarding the open/close block event to the
 * block entity.
 */
public class SarcophagusBlock extends WrightStoragePieceBlock {

    /** The grinding stone: vanilla's grindstone, pitched low and a little quieter. */
    private static final float SOUND_VOLUME = 0.7F;

    private static final float SOUND_PITCH = 0.5F;

    public SarcophagusBlock(Properties properties, @Nullable WrightPieceSpec spec) {
        super(properties, spec);
    }

    /**
     * Plays the stone-grinding sound of the lid sliding, from the middle of the sarcophagus.
     *
     * @param level  the level
     * @param origin the sarcophagus's first block
     * @param state  its first block's state
     */
    public static void playLidSound(Level level, BlockPos origin, BlockState state) {
        var back = state.getValue(FACING).getOpposite();
        var x = origin.getX() + 0.5D + back.getStepX() * 0.5D;
        var z = origin.getZ() + 0.5D + back.getStepZ() * 0.5D;
        var pitch = SOUND_PITCH + level.random.nextFloat() * 0.1F;
        level.playSound(null, x, origin.getY() + 0.5D, z, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, SOUND_VOLUME, pitch);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
        @NotNull Level level,
        @NotNull BlockState state,
        @NotNull BlockEntityType<T> type
    ) {
        // Only the client eases the lid; the server only counts openers.
        if (!level.isClientSide || type != PredatorBlockEntityTypes.WRIGHT_STORAGE.get()) {
            return null;
        }

        return (BlockEntityTicker<T>) (BlockEntityTicker<WrightStorageBlockEntity>) (tickLevel, tickPos, tickState, storage) -> storage
            .tickLid();
    }

    /**
     * The opener counter schedules this to notice players who left without closing the screen (vanilla's chest does the
     * same).
     */
    @Override
    protected void tick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        if (level.getBlockEntity(pos) instanceof WrightStorageBlockEntity storage) {
            storage.recheckOpen();
        }
    }

    /** Hands the lid's open/close event to the block entity - a plain block drops it. */
    @Override
    protected boolean triggerEvent(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, int id, int param) {
        super.triggerEvent(state, level, pos, id, param);
        var blockEntity = level.getBlockEntity(pos);
        return blockEntity != null && blockEntity.triggerEvent(id, param);
    }
}
