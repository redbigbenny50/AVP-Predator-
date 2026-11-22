package com.predator.common.gameplay.wright.skull;

import com.predator.common.registry.init.PredatorBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The block entity behind a placed xeno skull (floor or wall). It stores nothing: it exists so BLib's block renderer
 * can draw the caste's head model, and the caste comes from the block.
 */
public class XenoSkullBlockEntity extends BlockEntity {

    public XenoSkullBlockEntity(BlockPos pos, BlockState state) {
        super(PredatorBlockEntityTypes.XENO_SKULL.get(), pos, state);
    }

    public @Nullable XenoSkullCaste caste() {
        var block = getBlockState().getBlock();

        if (block instanceof XenoSkullBlock skull) {
            return skull.caste();
        }

        if (block instanceof XenoWallSkullBlock skull) {
            return skull.caste();
        }

        return null;
    }
}
