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
 * Nov 29 - the Veritanium Block. [stated] "it should be acid proof all aliens cant break it and its hardness is harder
 * than obsidian only veritanium picks can break it quickly", "veritanium muffles sound as well so it blocks sound like
 * wool does too", "should still sound like metal", yautja cannot break it, 9 ingots, not sold.
 * <p>
 * Acid, alien, yautja and sound rules are all tags (PredatorBlockTagProvider). This class only holds the mining speed.
 * [stated] Nov 29 - "any pickaxe diamond or above can drop it diamond as slow as wood and netherite as slow as iron on
 * obsidian ... to break it fast use veritanium but diamond and netherite are really slow":
 * </p>
 * <ul>
 * <li>a veritanium pickaxe mines it by vanilla's own rule for hardness 60: about 9 seconds bare, far less with
 * Efficiency;</li>
 * <li>a diamond pickaxe mines it exactly as a wooden pickaxe mines obsidian - about 125 seconds;</li>
 * <li>a netherite pickaxe (or any modded pickaxe at least that fast) exactly as an iron pickaxe mines obsidian - about
 * 42 seconds;</li>
 * <li>anything that cannot make it drop is never faster than the diamond pickaxe.</li>
 * </ul>
 * Efficiency, Haste, Mining Fatigue and the in-water and in-air penalties still apply, because the slow rates scale the
 * player's own dig speed rather than replacing it. The same method runs on the client and the server, so the crack
 * animation and the break agree.
 */
public class VeritaniumBlock extends Block {

    /** Vanilla's obsidian hardness: the slow rates are defined against it, whatever this block's own hardness is. */
    private static final float OBSIDIAN_HARDNESS = 50.0F;

    /**
     * Vanilla divides by this for a tool that cannot make the block drop - which is what wood and iron are to obsidian.
     */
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

        // A diamond-or-better pickaxe: swap its own tier speed for wood's (or iron's), keeping everything else the
        // player's dig speed carries - Efficiency, Haste, fatigue, water, air.
        var tierSpeed = held.getItem() instanceof TieredItem tiered ? tiered.getTier().getSpeed() : held.getDestroySpeed(state);
        var slowSpeed = tierSpeed >= NETHERITE_TIER_SPEED ? IRON_SPEED : WOOD_SPEED;
        var scale = slowSpeed / Math.max(1.0F, tierSpeed);
        return player.getDestroySpeed(state) * scale / OBSIDIAN_HARDNESS / WRONG_TOOL_DIVISOR;
    }
}
