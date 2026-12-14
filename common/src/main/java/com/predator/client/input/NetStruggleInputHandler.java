package com.predator.client.input;

import com.predator.Predator;
import com.predator.client.net.ClientNetState;
import com.predator.common.network.packet.C2SNetStruggleMashPayload;
import net.minecraft.client.Minecraft;

/**
 * Client half of the net struggle bar. Deliberately identical to avp_alien's {@code HostStruggleInputHandler} (space or
 * left-click, edge-detected) so it is the same muscle memory as escaping a facehugger. Both keys are swallowed so
 * mashing doesn't swing or jump; the server rate-limits, so this only reports edges.
 */
public final class NetStruggleInputHandler {

    private static boolean jumpWasDown;

    private static boolean attackWasDown;

    private NetStruggleInputHandler() {
        throw new UnsupportedOperationException();
    }

    public static void handle(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null || minecraft.screen != null) {
            jumpWasDown = false;
            attackWasDown = false;

            return;
        }

        if (!ClientNetState.isNetted(minecraft.player.getId())) {
            jumpWasDown = false;
            attackWasDown = false;

            return;
        }

        // The jump key's own state is released every tick below, and the OS key repeat sets it again, so a held key
        // read as a stream of fresh presses (an automatic mash). For a keyboard key, read the physical key instead.
        var jumpKey = com.mojang.blaze3d.platform.InputConstants.getKey(minecraft.options.keyJump.saveString());
        var jumpDown = jumpKey.getType() == com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM
            ? com.mojang.blaze3d.platform.InputConstants.isKeyDown(minecraft.getWindow().getWindow(), jumpKey.getValue())
            : minecraft.options.keyJump.isDown();
        var attackDown = minecraft.options.keyAttack.isDown();
        var mashed = (jumpDown && !jumpWasDown) || (attackDown && !attackWasDown);

        jumpWasDown = jumpDown;
        attackWasDown = attackDown;

        if (mashed) {
            Predator.MOD.networking().sendToServer(C2SNetStruggleMashPayload.INSTANCE);
        }

        while (minecraft.options.keyAttack.consumeClick()) {
            // Swallow the swing: the click is a struggle input, not an attack.
        }

        while (minecraft.options.keyJump.consumeClick()) {
            // Swallow the jump: it is a struggle input.
        }

        // Consuming the click left the key held, and the player's movement reads the held state, so a netted player
        // still jumped. Released here (before the player ticks); the next press sets it again, which is the mash.
        minecraft.options.keyJump.setDown(false);
    }
}
