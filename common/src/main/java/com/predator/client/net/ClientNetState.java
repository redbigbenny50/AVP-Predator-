package com.predator.client.net;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which entity ids the client believes are netted. Ids, not UUIDs: the render layer needs a cheap per-frame lookup.
 * Cleared on disconnect, since ids are reused across sessions.
 */
public final class ClientNetState {

    /** Concurrent: the render thread reads this while the network thread writes it. */
    private static final Set<Integer> NETTED = ConcurrentHashMap.newKeySet();

    private ClientNetState() {
        throw new UnsupportedOperationException();
    }

    public static boolean isNetted(int entityId) {
        return NETTED.contains(entityId);
    }

    public static void set(int entityId, boolean netted) {
        if (netted) {
            NETTED.add(entityId);
        } else {
            NETTED.remove(entityId);
        }
    }

    public static void clear() {
        NETTED.clear();
    }
}
