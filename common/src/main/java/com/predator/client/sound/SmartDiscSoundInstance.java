package com.predator.client.sound;

import com.predator.common.gameplay.entity.projectile.SmartDiscProjectile;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * The disc's flight hum. A tickable instance rather than {@code level.playSound}, so it follows the disc and stops
 * itself the moment the disc is gone.
 */
public class SmartDiscSoundInstance extends AbstractTickableSoundInstance {

    private final SmartDiscProjectile disc;

    public SmartDiscSoundInstance(SmartDiscProjectile disc) {
        super(PredatorSoundEvents.SMART_DISC_LOOP.get(), SoundSource.PLAYERS, disc.getRandom());

        this.disc = disc;
        this.looping = true;
        this.delay = 0;
        this.volume = 1.0F;
        this.x = disc.getX();
        this.y = disc.getY();
        this.z = disc.getZ();
    }

    @Override
    public void tick() {
        if (disc.isRemoved() || !disc.isAlive()) {
            stop();

            return;
        }

        x = disc.getX();
        y = disc.getY();
        z = disc.getZ();
    }
}
