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
 * Nov 21 - sends the predMaskHud game rule to each player: a game rule lives on the server and is not sent to clients
 * on its own, and the mask HUD is drawn on the client.
 * <p>
 * Checked every tick against what each player was last sent - a map lookup per player - so a player gets it the first
 * tick they are in a level after joining and again the tick the rule is changed, with no login hook needed. Keyed
 * weakly, so a player who leaves is forgotten with their object. (Entities compare by id, and a respawned player keeps
 * its id, so a respawn is not sent again - the client still holds the value.)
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
