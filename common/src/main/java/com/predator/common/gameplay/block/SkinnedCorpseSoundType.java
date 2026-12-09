package com.predator.common.gameplay.block;

import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.SoundType;
import org.jetbrains.annotations.NotNull;

/**
 * The skinned corpse's block sounds: a short cut repeated while mining ({@code corpse.hit}), the full louder slash on
 * break ({@code corpse.break}), slime for the rest. The getters are overridden so the sound events resolve on first
 * use, since the block is built before they are bound. The files are pitched up 2x and 1.25x to undo vanilla's hit
 * (0.5) and break (0.8) pitch.
 */
public class SkinnedCorpseSoundType extends SoundType {

    public SkinnedCorpseSoundType() {
        super(
            1.0F,
            1.0F,
            SoundEvents.SLIME_BLOCK_BREAK,
            SoundEvents.SLIME_BLOCK_STEP,
            SoundEvents.SLIME_BLOCK_PLACE,
            SoundEvents.SLIME_BLOCK_HIT,
            SoundEvents.SLIME_BLOCK_FALL
        );
    }

    @Override
    public @NotNull SoundEvent getBreakSound() {
        return PredatorSoundEvents.CORPSE_BREAK.get();
    }

    @Override
    public @NotNull SoundEvent getHitSound() {
        return PredatorSoundEvents.CORPSE_HIT.get();
    }
}
