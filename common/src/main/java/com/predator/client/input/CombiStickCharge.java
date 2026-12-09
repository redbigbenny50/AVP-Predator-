package com.predator.client.input;

import com.predator.common.gameplay.item.combistick.CombiStickItem;
import net.minecraft.world.entity.player.Player;

/**
 * How far into a combi stick throw the player is, read from vanilla's item-use state (the throw is a right-click hold).
 * Client-side and for the pose only; the server works out its own power in {@code releaseUsing}.
 */
public final class CombiStickCharge {

    /** Ticks of hold before the wind-up pose begins. */
    public static final int MIN_CHARGE_TICKS = 6;

    private CombiStickCharge() {
        throw new UnsupportedOperationException();
    }

    /** {@return ticks the throw has been held, or 0 if it is not being held} */
    public static int charge(Player player) {
        if (player == null || !player.isUsingItem() || !(player.getUseItem().getItem() instanceof CombiStickItem)) {
            return 0;
        }

        return player.getUseItem().getUseDuration(player) - player.getUseItemRemainingTicks();
    }

    public static boolean charging(Player player) {
        return charge(player) >= MIN_CHARGE_TICKS;
    }
}
