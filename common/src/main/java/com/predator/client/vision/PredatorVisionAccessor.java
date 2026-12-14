package com.predator.client.vision;

import com.predator.client.compatibility.PredatorClientCompatibility;
import com.predator.common.gameplay.component.PredatorVisionMode;
import com.predator.common.registry.init.PredatorDataComponents;
import com.predator.common.registry.init.item.PredatorArmorItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Resolves the local player's vision mode from the predator helmet they wear. Returns
 * {@link PredatorVisionMode#REGULAR} with no helmet, or when Sodium compatibility has visions disabled.
 * <p>
 * A key press is predicted: the mode it picked is returned at once and kept until the helmet synced back from the
 * server carries it, so the view doesn't snap back to the old mode on a slow connection, and a second press can't be
 * worked out from the stale helmet. Render and client thread only (they are the same thread).
 */
public final class PredatorVisionAccessor {

    /**
     * How long a pick may wait for the server before the helmet's own mode is trusted again. Generous, so a lag spike
     * doesn't undo a pick the server is about to confirm.
     */
    private static final long PENDING_TIMEOUT_MS = 5000L;

    /** The mode the last key press picked, until the synced helmet matches it; null when nothing is waiting. */
    private static PredatorVisionMode pendingMode;

    /** The helmet's mode when the key was pressed. If the helmet changes to anything else, the server has answered. */
    private static PredatorVisionMode pendingFrom;

    private static long pendingSinceMs;

    private PredatorVisionAccessor() {
        throw new UnsupportedOperationException();
    }

    /**
     * {@return the mode the worn helmet is in, or the one just picked while the server hasn't confirmed it yet} This is
     * the mask's mode whatever the camera does; {@link #viewedVisionMode()} is what is shown.
     */
    public static PredatorVisionMode currentVisionMode() {
        if (PredatorClientCompatibility.areVisionsDisabledBySodium()) {
            return PredatorVisionMode.REGULAR;
        }

        var player = Minecraft.getInstance().player;

        if (player == null) {
            pendingMode = null;
            return PredatorVisionMode.REGULAR;
        }

        var helmet = player.getItemBySlot(EquipmentSlot.HEAD);

        if (!helmet.is(PredatorArmorItems.JUNGLE_PREDATOR_HELMET.get())) {
            pendingMode = null;
            return PredatorVisionMode.REGULAR;
        }

        var stored = helmet.getOrDefault(PredatorDataComponents.VISION_MODE.get(), PredatorVisionMode.REGULAR);
        var pending = pendingMode;

        if (pending == null) {
            return stored;
        }

        if (pending == stored) {
            pendingMode = null;
            return stored;
        }

        if (stored != pendingFrom || System.currentTimeMillis() - pendingSinceMs > PENDING_TIMEOUT_MS) {
            // The server answered with another mode, or never took the press (the helmet changed under it): show the
            // real mode, with the wipe.
            pendingMode = null;
            PredatorVisionTransition.begin(pending, stored);
            return stored;
        }

        return pending;
    }

    /** Records a key press's pick until the helmet synced from the server carries it. */
    public static void predict(PredatorVisionMode from, PredatorVisionMode mode) {
        pendingFrom = from;
        pendingMode = mode;
        pendingSinceMs = System.currentTimeMillis();
    }

    /** {@return whether a key press's pick is still waiting for the server} Further presses wait for it. */
    public static boolean isAwaitingServer() {
        currentVisionMode();
        return pendingMode != null;
    }

    /**
     * {@return whether the local player is looking through their own mask} First person, not a spectator, and the
     * camera on themselves. Anywhere else all of the vision stands down, night brightness included: a detached camera
     * would heat-colour the wearer and give away their position, and a spectated mob's view isn't the mask's.
     */
    public static boolean isLookingThroughMask() {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;

        if (player == null || player.isSpectator() || minecraft.getCameraEntity() != player) {
            return false;
        }

        // Null while the world's first frames run; treated as first person, as before.
        var cameraType = minecraft.options.getCameraType();
        return cameraType == null || cameraType.isFirstPerson();
    }

    /** {@return the mode the wearer sees now} {@link #currentVisionMode()}, or REGULAR when not looking through it. */
    public static PredatorVisionMode viewedVisionMode() {
        return isLookingThroughMask() ? currentVisionMode() : PredatorVisionMode.REGULAR;
    }

    /** @return true if an entity-sorting vision (thermal or EM) is shown through the worn mask; night isn't one */
    public static boolean isAnyVisionActive() {
        return viewedVisionMode().classifiesEntities();
    }

    /** @return true while the worn mask shows night vision */
    public static boolean isNightVisionActive() {
        return viewedVisionMode() == PredatorVisionMode.NIGHT;
    }
}
