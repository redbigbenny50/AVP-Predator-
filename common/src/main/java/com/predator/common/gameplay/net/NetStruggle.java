package com.predator.common.gameplay.net;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * A netted player's struggle bar, the same mechanic as avp_alien's {@code HostStruggle} (only the gain per mash
 * differs). Mobs are simply held. The mash cooldown caps autoclickers; the bar decays after a short grace, so it must
 * be filled in one effort.
 */
public final class NetStruggle {

    /** Minimum ticks between two accepted mashes, as in HostStruggle. */
    public static final int MASH_COOLDOWN_TICKS = 3;

    /** Bar fill per accepted mash: 1/40 rather than the drone's 1/60, as a net is weaker than a xenomorph's grip. */
    private static final float MASH_GAIN = 1.0F / 40.0F;

    /** Ticks of silence before the bar starts bleeding back down. */
    private static final int DECAY_GRACE_TICKS = 10;

    /** Decay per tick once the grace has lapsed. */
    private static final float DECAY_PER_TICK = 1.0F / 400.0F;

    private static final Map<ServerPlayer, State> STRUGGLES = new WeakHashMap<>();

    private NetStruggle() {
        throw new UnsupportedOperationException();
    }

    /** Driven from the player's own tick, so the bar is torn down even if whatever netted them is gone. */
    public static void tickPlayer(Player player) {
        if (player.level().isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        if (!PredatorNet.isNetted(player)) {
            end(serverPlayer);

            return;
        }

        var state = STRUGGLES.computeIfAbsent(serverPlayer, NetStruggle::begin);
        var now = serverPlayer.level().getGameTime();

        if (now - state.lastInputTick > DECAY_GRACE_TICKS) {
            state.fill = Math.max(0.0F, state.fill - DECAY_PER_TICK);
        }

        state.bar.setProgress(Math.clamp(state.fill, 0.0F, 1.0F));

        if (state.fill >= 1.0F) {
            end(serverPlayer);
            PredatorNet.release(serverPlayer);
        }
    }

    /** A mash arrived from the client. Rate-limited; ignored if the player is not actually netted. */
    public static void onMash(ServerPlayer player) {
        var state = STRUGGLES.get(player);

        if (state == null || !PredatorNet.isNetted(player)) {
            return;
        }

        var now = player.level().getGameTime();

        if (now - state.lastInputTick < MASH_COOLDOWN_TICKS) {
            // Too soon: an autoclicker earns nothing here.
            return;
        }

        state.lastInputTick = now;
        state.fill = Math.min(1.0F, state.fill + MASH_GAIN);
    }

    private static State begin(ServerPlayer player) {
        var bar = new ServerBossEvent(
            Component.translatable("bossbar.avp_predator.net_struggle"),
            BossEvent.BossBarColor.WHITE,
            BossEvent.BossBarOverlay.PROGRESS
        );

        // Shown to the struggling player alone.
        bar.addPlayer(player);

        return new State(bar);
    }

    /**
     * Always removes the player from the bar; one left attached would stay on screen. Also called when a netted player
     * logs out, since they are never ticked again and the bar would keep the old player object alive.
     */
    public static void end(ServerPlayer player) {
        var state = STRUGGLES.remove(player);

        if (state != null) {
            state.bar.removeAllPlayers();
        }
    }

    private static final class State {

        private final ServerBossEvent bar;

        private float fill;

        private long lastInputTick;

        private State(ServerBossEvent bar) {
            this.bar = bar;
        }
    }
}
