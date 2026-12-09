package com.predator.mixin;

import com.predator.common.gameplay.item.combistick.CombiStickDelayedStrike;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Defers a combi stick's damage until the thrust lands. Cancels {@code Player.attack} at HEAD and calls it again later,
 * so damage, knockback, durability, enchantments and sweep all still apply. A common mixin: the deferral must happen on
 * the server.
 */
@Mixin(Player.class)
public abstract class MixinPlayer_CombiStickDelayedStrike {

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void avp_predator$deferCombiStickStrike(Entity target, CallbackInfo callback) {
        if (CombiStickDelayedStrike.defer((Player) (Object) this, target)) {
            callback.cancel();
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void avp_predator$releaseCombiStickStrike(CallbackInfo callback) {
        CombiStickDelayedStrike.tick((Player) (Object) this);
    }
}
