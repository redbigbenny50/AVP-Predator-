package com.predator.common.gameplay.hud;

import com.predator.Predator;
import com.predator.common.network.packet.S2CMaskHudPayload;
import com.predator.common.registry.init.PredatorGameRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Sends the predMaskHud game rule to each player, since game rules are not synced and the HUD is client-side. Each tick
 * compares against what each player was last sent, so joins and rule changes need no hooks. Keyed weakly, so a player
 * who leaves is forgotten.
 */
public final class MaskHudSync {

    private static final Map<ServerPlayer, Boolean> SENT = new WeakHashMap<>();

    private MaskHudSync() {
        throw new UnsupportedOperationException();
    }

    /**
     * Every level tick: tells any player in this level who has not been told, or was told the other value.
     *
     * @param level the level that ticked
     */
    public static void tickLevel(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        var enabled = serverLevel.getServer().getGameRules().getBoolean(PredatorGameRules.PRED_MASK_HUD);

        for (var player : serverLevel.players()) {
            var sent = SENT.get(player);

            if (sent == null || sent != enabled) {
                SENT.put(player, enabled);
                Predator.MOD.networking().sendToClient(player, new S2CMaskHudPayload(enabled));
            }
        }
    }
}
