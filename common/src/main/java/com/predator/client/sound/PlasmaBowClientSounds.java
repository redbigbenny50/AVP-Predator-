package com.predator.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * Client entry point for the plasma bow's hold loop.
 * <p>
 * Kept separate so PlasmaBowItem, which runs on both sides, never names {@code Minecraft} and so loads on a dedicated
 * server.
 */
public final class PlasmaBowClientSounds {

    private PlasmaBowClientSounds() {
        throw new UnsupportedOperationException();
    }

    public static void startHold(Player player) {
        Minecraft.getInstance().getSoundManager().play(new PlasmaBowHoldSound(player));
    }
}
