package com.predator.common.gameplay.block;

import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * The Veritanium Block. Acid, alien, yautja and sound-muffling rules are tags (PredatorBlockTagProvider); this class
 * only sets mining speed. A veritanium pickaxe mines it normally (hardness 60). A diamond pickaxe mines it as wood
 * mines obsidian, a netherite-speed pickaxe as iron mines obsidian, and anything that cannot drop it is never faster
 * than diamond. The slow rates scale the player's own dig speed, so Efficiency, Haste and penalties still apply, and
 * client and server agree.
 */
public class VeritaniumBlock extends Block {

    /** Vanilla's obsidian hardness: the slow rates are defined against it, whatever this block's own hardness is. */
    private static final float OBSIDIAN_HARDNESS = 50.0F;

    /** Vanilla divides by this for a tool that cannot make the block drop (wood and iron on obsidian). */
    private static final float WRONG_TOOL_DIVISOR = 100.0F;

    private static final float WOOD_SPEED = 2.0F;

    private static final float IRON_SPEED = 6.0F;

    /** Vanilla's netherite tier speed: a pickaxe at least this fast gets the "iron on obsidian" rate. */
    private static final float NETHERITE_TIER_SPEED = 9.0F;

    public VeritaniumBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected float getDestroyProgress(
        @NotNull BlockState state,
        @NotNull Player player,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos
    ) {
        var vanilla = super.getDestroyProgress(state, player, level, pos);
        var held = player.getMainHandItem();

        if (vanilla <= 0.0F || held.is(PredatorItems.VERITANIUM_PICKAXE.get())) {
            return vanilla;
        }

        var woodOnObsidian = WOOD_SPEED / OBSIDIAN_HARDNESS / WRONG_TOOL_DIVISOR;

        if (!player.hasCorrectToolForDrops(state)) {
            return Math.min(vanilla, woodOnObsidian);
        }

        // A diamond-or-better pickaxe: swap its tier speed for wood's (or iron's), keeping the rest of the dig speed.
        var tierSpeed = held.getItem() instanceof TieredItem tiered ? tiered.getTier().getSpeed() : held.getDestroySpeed(state);
        var slowSpeed = tierSpeed >= NETHERITE_TIER_SPEED ? IRON_SPEED : WOOD_SPEED;
        var scale = slowSpeed / Math.max(1.0F, tierSpeed);
        return player.getDestroySpeed(state) * scale / OBSIDIAN_HARDNESS / WRONG_TOOL_DIVISOR;
    }
}
