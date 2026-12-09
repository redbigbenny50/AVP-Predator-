package com.predator.client.compatibility;

import com.blib.api.BLibAPI;
import com.predator.common.gameplay.component.PredatorVisionMode;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.Locale;

/**
 * Client-side compatibility helpers for the predator module. Mod presence comes from {@code BLibAPI.isModLoaded}, which
 * is loader-agnostic and needs no reflection.
 */
public final class PredatorClientCompatibility {

    private static final Component SODIUM_VISION_INCOMPATIBLE_MESSAGE = Component.literal(
        "Predator visions are currently incompatible with Sodium and will work with it soon in a future update."
    );

    private static Boolean sodiumLoadedCache;

    private PredatorClientCompatibility() {
        throw new UnsupportedOperationException();
    }

    public static boolean isSodiumLoaded() {
        Boolean cached = sodiumLoadedCache;

        if (cached == null) {
            cached = detectModLoaded("sodium");
            sodiumLoadedCache = cached;
        }

        return cached;
    }

    /**
     * Always false: visions run with Sodium, since BLib's terrain mask fixup covers Sodium's chunk shaders. Return
     * {@code isSodiumLoaded()} to block visions under Sodium again. If terrain looks flat while entities look right,
     * test with {@code -Dblib.terrainMaskFixup=false}.
     */
    public static boolean areVisionsDisabledBySodium() {
        return false;
    }

    /**
     * Whether a shader pack hides the vision while it still cycles. Always false now: the vision displays under packs.
     */
    public static boolean isVisionDisplaySuppressedByShaderPack() {
        // Return BLibPostEffectFramework.isShaderModActive() here to bring back the notice if a pack defeats the
        // vision.
        return false;
    }

    /**
     * Tells the wearer which mode they selected and that a shader pack hides it, so it does not look like a broken
     * keybind. Uses the action bar, since a chat line per keypress would be spam.
     */
    public static void sendShaderPackVisionSuppressedMessage(Player player, PredatorVisionMode mode) {
        player.displayClientMessage(
            Component.literal("Vision: " + displayName(mode) + " — not displayed while a shader pack is active."),
            true
        );
    }

    /** {@code ELECTROMAGNETIC} becomes {@code Electromagnetic} for the status line. */
    private static String displayName(PredatorVisionMode mode) {
        var raw = mode.name().toLowerCase(Locale.ROOT);

        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    public static void sendSodiumVisionIncompatibleMessage(Player player) {
        player.displayClientMessage(SODIUM_VISION_INCOMPATIBLE_MESSAGE, false);
    }

    /** No reflection on purpose: CurseForge's scanners flag reflective class lookups and they slow manual review. */
    private static boolean detectModLoaded(String modId) {
        return BLibAPI.isModLoaded(modId);
    }
}
