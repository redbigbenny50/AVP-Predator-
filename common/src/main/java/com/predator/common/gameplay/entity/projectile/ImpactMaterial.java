package com.predator.common.gameplay.entity.projectile;

import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Which impact sound a block gets, classified by its vanilla SoundType rather than a block list, so modded blocks are
 * covered automatically. Anything not clearly wood, metal or stone is GENERAL.
 */
public final class ImpactMaterial {

    private ImpactMaterial() {
        throw new UnsupportedOperationException();
    }

    /** {@return the sound the disc makes striking this block} */
    public static SoundEvent forBlock(BlockState state) {
        var sound = state.getSoundType();

        if (isWood(sound)) {
            return PredatorSoundEvents.SMART_DISC_HIT_WOOD.get();
        }

        if (isMetal(sound)) {
            return PredatorSoundEvents.SMART_DISC_HIT_METAL.get();
        }

        if (isStone(sound)) {
            return PredatorSoundEvents.SMART_DISC_HIT_STONE.get();
        }

        return PredatorSoundEvents.SMART_DISC_HIT_GENERAL.get();
    }

    /** Bamboo and cherry are wood despite their own sound types; ladders are wooden too. */
    private static boolean isWood(SoundType sound) {
        return sound == SoundType.WOOD
            || sound == SoundType.BAMBOO_WOOD
            || sound == SoundType.CHERRY_WOOD
            || sound == SoundType.NETHER_WOOD
            || sound == SoundType.LADDER;
    }

    /** Copper, netherite and chains all read as metal to a thrown blade. */
    private static boolean isMetal(SoundType sound) {
        return sound == SoundType.METAL
            || sound == SoundType.COPPER
            || sound == SoundType.COPPER_BULB
            || sound == SoundType.COPPER_GRATE
            || sound == SoundType.NETHERITE_BLOCK
            || sound == SoundType.ANCIENT_DEBRIS
            || sound == SoundType.CHAIN;
    }

    /** Ore counts as stone. */
    private static boolean isStone(SoundType sound) {
        return sound == SoundType.STONE
            || sound == SoundType.DEEPSLATE
            || sound == SoundType.DEEPSLATE_BRICKS
            || sound == SoundType.DEEPSLATE_TILES
            || sound == SoundType.POLISHED_DEEPSLATE
            || sound == SoundType.CALCITE
            || sound == SoundType.TUFF
            || sound == SoundType.BASALT
            || sound == SoundType.NETHER_ORE
            || sound == SoundType.GILDED_BLACKSTONE;
    }
}
