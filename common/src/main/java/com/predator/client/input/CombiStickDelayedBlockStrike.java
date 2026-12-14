package com.predator.client.input;

import com.predator.common.gameplay.item.combistick.CombiStickDelayedStrike;
import com.predator.common.gameplay.item.combistick.CombiStickItem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * Holds a combi stick's block break until the thrust lands: the break is cancelled, remembered and replayed later.
 * Cancelling progress while {@code attackAnim > 0} does not work, since the swing has not started yet when
 * {@code startDestroyBlock} runs (and creative breaks instantly on that call). Client-side only: block breaking is
 * client-driven, so mirroring it on the server would break twice.
 */
public final class CombiStickDelayedBlockStrike {

    @Nullable
    private static BlockPos pendingPos;

    @Nullable
    private static Direction pendingFace;

    private static int dueTick;

    private static boolean releasing;

    private CombiStickDelayedBlockStrike() {
        throw new UnsupportedOperationException();
    }

    /** {@return true if this break was deferred and the caller should cancel} */
    public static boolean defer(BlockPos pos, Direction face) {
        // Re-entrancy guard: release() calls startDestroyBlock again and comes straight back through here.
        if (releasing) {
            return false;
        }

        var player = Minecraft.getInstance().player;

        if (player == null || !CombiStickItem.isExtendedInHand(player)) {
            return false;
        }

        // A new click replaces the pending break rather than queueing: holding the button calls this every tick.
        pendingPos = pos;
        pendingFace = face;
        dueTick = player.tickCount + CombiStickDelayedStrike.STRIKE_DELAY_TICKS;

        return true;
    }

    /** Whether a deferred break is waiting for the thrust to land (the wind-up). */
    public static boolean isWindingUp() {
        return pendingPos != null;
    }

    /** Called each client tick (MixinMinecraft_HandCaster); performs the break once the thrust has landed. */
    public static void tick() {
        if (pendingPos == null) {
            return;
        }

        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;

        if (player == null || minecraft.gameMode == null) {
            avp_predator$clear();

            return;
        }

        if (player.tickCount < dueTick) {
            return;
        }

        var pos = pendingPos;
        var face = pendingFace;

        avp_predator$clear();

        // The spear may have left the hand, or the block may already be gone.
        if (!CombiStickItem.isExtendedInHand(player) || player.level().getBlockState(pos).isAir()) {
            return;
        }

        releasing = true;

        try {
            minecraft.gameMode.startDestroyBlock(pos, face == null ? Direction.UP : face);
        } finally {
            // In finally: a flag stuck on after a throw would disable the delay for the rest of the session.
            releasing = false;
        }
    }

    private static void avp_predator$clear() {
        pendingPos = null;
        pendingFace = null;
    }
}
