package com.predator.client.animation.item;

import com.blib.internal.client.animation.AzAnimatorAccessor;
import com.predator.common.gameplay.item.GauntletItem;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * Stops the gauntlet's clips when it is rendered in a hand it is not worn in. The server sends {@code ready} while it
 * is in the offhand and just goes quiet when it leaves, and a loop never ends on its own, so without this a gauntlet
 * moved to the main hand kept its arm pose. Cheap: an item check, two null checks and a state read.
 */
public final class GauntletHeldGuard {

    private GauntletHeldGuard() {
        throw new UnsupportedOperationException();
    }

    public static void stopIfNotWorn(LivingEntity holder, ItemStack stack) {
        if (!stack.is(PredatorItems.GAUNTLET.get())) {
            return;
        }

        if (holder instanceof Player player && GauntletItem.isEquipped(player, stack)) {
            return;
        }

        var animator = AzAnimatorAccessor.<UUID, ItemStack>getOrNull(stack);

        if (animator == null) {
            return;
        }

        var track = animator.getAnimationTrackContainer().getOrNull(GauntletAnimator.TRACK);

        if (track == null || (track.currentAnimation() == null && track.stateMachine().isStopped())) {
            return;
        }

        // stop() alone keeps currentAnimation, and the arm gate draws the arm while there is one; clear it and the
        // queue too.
        track.stateMachine().stop();
        track.setCurrentAnimation(null);
        track.animationQueue().clear();
    }
}
