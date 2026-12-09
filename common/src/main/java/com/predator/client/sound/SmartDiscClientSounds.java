package com.predator.client.sound;

import com.predator.common.gameplay.entity.projectile.SmartDiscProjectile;
import net.minecraft.client.Minecraft;

/**
 * Client entry point for the disc's flight hum. Kept separate so the projectile, which runs on both sides, never names
 * {@code Minecraft} directly and cannot crash a dedicated server.
 */
public final class SmartDiscClientSounds {

    private SmartDiscClientSounds() {
        throw new UnsupportedOperationException();
    }

    public static void startLoop(SmartDiscProjectile disc) {
        Minecraft.getInstance().getSoundManager().play(new SmartDiscSoundInstance(disc));
    }
}
