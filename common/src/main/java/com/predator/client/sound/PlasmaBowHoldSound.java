package com.predator.client.sound;

import com.predator.common.gameplay.item.bow.PlasmaBowItem;
import com.predator.common.registry.init.PredatorSoundEvents;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/**
 * The plasma charge hum while the bow is held drawn. Tickable rather than a one-shot {@code playSound} so it can stop:
 * each tick it checks the player is still drawing this bow and stops when not. It follows the player.
 */
public class PlasmaBowHoldSound extends AbstractTickableSoundInstance {

    private final Player player;

    public PlasmaBowHoldSound(Player player) {
        super(PredatorSoundEvents.PLASMA_BOW_HOLD.get(), SoundSource.PLAYERS, player.getRandom());

        this.player = player;
        this.looping = true;
        this.delay = 0;
        this.volume = 1.0F;
        this.x = player.getX();
        this.y = player.getY();
        this.z = player.getZ();
    }

    @Override
    public void tick() {
        if (!stillDrawing()) {
            stop();

            return;
        }

        x = player.getX();
        y = player.getY();
        z = player.getZ();
    }

    /** Every condition that ends a draw, in one place, so the loop cannot leak. */
    private boolean stillDrawing() {
        return player.isAlive()
            && !player.isRemoved()
            && player.isUsingItem()
            && player.getUseItem().getItem() instanceof PlasmaBowItem;
    }
}
