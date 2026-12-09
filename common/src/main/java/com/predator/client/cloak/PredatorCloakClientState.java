package com.predator.client.cloak;

import com.predator.common.gameplay.cloak.PredatorCloak;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side cache of which entity ids currently have their cloak field up, fed by {@code S2CCloakStatePayload}.
 * <p>
 * Entity ids rather than UUIDs because that is what the packet carries and what the renderer has in hand; ids are
 * stable for the lifetime of a tracked entity, and a stale id simply never matches anything again.
 */
public final class PredatorCloakClientState {

    private static final Set<Integer> CLOAKED = ConcurrentHashMap.newKeySet();

    /**
     * The UUID each cloaked id belonged to. Network ids are reused and a mob that dies or leaves tracking never sends
     * an uncloak packet, so a mismatched UUID drops the stale entry instead of cloaking the id's next owner.
     */
    private static final java.util.Map<Integer, java.util.UUID> OWNER = new ConcurrentHashMap<>();

    private PredatorCloakClientState() {
        throw new UnsupportedOperationException();
    }

    /** Installs the client view into the common facade. Called once from client init. */
    public static void install() {
        PredatorCloak.setClientView(PredatorCloakClientState::isCloaked);
    }

    public static void set(int entityId, boolean cloaked) {
        if (cloaked) {
            CLOAKED.add(entityId);
            var level = Minecraft.getInstance().level;
            var entity = level == null ? null : level.getEntity(entityId);

            if (entity != null) {
                OWNER.put(entityId, entity.getUUID());
            } else {
                OWNER.remove(entityId); // bound on first sight
            }
        } else {
            CLOAKED.remove(entityId);
            OWNER.remove(entityId);
        }
    }

    public static boolean isCloaked(LivingEntity entity) {
        if (CLOAKED.isEmpty() || !CLOAKED.contains(entity.getId())) {
            return false;
        }

        var owner = OWNER.putIfAbsent(entity.getId(), entity.getUUID());

        if (owner != null && !owner.equals(entity.getUUID())) {
            // The id now belongs to someone else: the cloak it recorded is long gone.
            CLOAKED.remove(entity.getId());
            OWNER.remove(entity.getId());
            return false;
        }

        return true;
    }

    /** {@return the entity ids currently believed cloaked} Used by the wet-loop sound manager. */
    public static java.util.Set<Integer> cloakedIds() {
        return CLOAKED;
    }

    /** Dropped on world change; ids are only meaningful within one level. */
    public static void clear() {
        CLOAKED.clear();
        OWNER.clear();
    }

    /**
     * {@return {@code true} when the local player should see through {@code entity}'s cloak anyway}
     * <p>
     * True only when the local player is cloak-immune ({@code avp_predator:cloak_immune} tag). The wearer is not
     * exempt: in third person they must see their own cloak, or there is no feedback that it works.
     */
    public static boolean seesThrough(LivingEntity entity) {
        return PredatorCloak.isImmune(Minecraft.getInstance().player);
    }
}
