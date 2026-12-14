package com.predator.mixin.cloak;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.predator.common.gameplay.cloak.PredatorCloakManager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Landing a melee blow drops the field for two seconds, then it comes back with no cooldown. Ranged attacks
 * deliberately don't trigger it, so shooting from cover stays hidden. Only a blow that actually hurt counts: a swing at
 * a mob still flashing from the last hit, an invulnerable one, a boat or an item frame leaves the cloak up (the
 * mob-side twin, MixinMob_CloakMeleeReveal, checks the same).
 */
@Mixin(Player.class)
public abstract class MixinPlayer_CloakMeleeReveal {

    @ModifyExpressionValue(
        method = "attack",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"
        )
    )
    private boolean predator$revealOnMelee(boolean hurt) {
        var self = Player.class.cast(this);

        if (hurt && !self.level().isClientSide) {
            PredatorCloakManager.onMeleeHit(self);
        }

        return hurt;
    }
}
