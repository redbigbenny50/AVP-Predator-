package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaFightState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nov 8 - a fighter who dies outright (the void, /kill: damage the arena's rescue cannot catch) drops nothing. Their
 * own gear is safe in arena storage; everything they hold came from the arena - including unmarked things crafted from
 * arena gear, which would otherwise lie on the ground for anyone.
 */
@Mixin(Player.class)
public abstract class MixinPlayer_ArenaDeathDrops {

    @Inject(method = "dropEquipment", at = @At("HEAD"), cancellable = true)
    private void avp_predator$arenaDropsNothing(CallbackInfo ci) {
        var self = (Player) (Object) this;

        if (!self.level().isClientSide && ArenaFightState.isFighting(self)) {
            self.getInventory().clearContent();
            ci.cancel();
        }
    }
}
