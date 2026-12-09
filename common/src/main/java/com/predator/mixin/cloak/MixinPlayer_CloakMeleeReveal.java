package com.predator.mixin.cloak;

import com.predator.common.gameplay.cloak.PredatorCloakManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Landing a melee blow drops the field for two seconds, then it comes back with no cooldown. Ranged attacks
 * deliberately don't trigger it, so shooting from cover stays hidden.
 */
@Mixin(Player.class)
public abstract class MixinPlayer_CloakMeleeReveal {

    @Inject(method = "attack", at = @At("TAIL"))
    private void predator$revealOnMelee(Entity target, CallbackInfo callbackInfo) {
        var self = Player.class.cast(this);

        if (self.level().isClientSide) {
            return;
        }

        PredatorCloakManager.onMeleeHit(self);
    }
}
