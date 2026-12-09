package com.predator.client.handcaster;

import net.minecraft.world.entity.LivingEntity;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client cache of entity ids winding up a hand-caster shot, fed by {@code S2CCasterChargePayload} and read by the
 * third-person arm pose. Keyed by entity id because the pose mixin runs for every rendered player, remote ones too.
 */
public final class CasterChargeClientState {

    private static final Set<Integer> CHARGING = ConcurrentHashMap.newKeySet();

    private CasterChargeClientState() {
        throw new UnsupportedOperationException();
    }

    public static void set(int entityId, boolean charging) {
        if (charging) {
            CHARGING.add(entityId);
        } else {
            CHARGING.remove(entityId);
        }
    }

    public static boolean isCharging(LivingEntity entity) {
        return entity != null && CHARGING.contains(entity.getId());
    }

    /** Called on disconnect: ids are per-session and a stale one would raise a stranger's arm next world. */
    public static void clear() {
        CHARGING.clear();
    }
}
