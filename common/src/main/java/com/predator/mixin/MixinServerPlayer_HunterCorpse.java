package com.predator.mixin;

import com.predator.common.gameplay.hunt.SkinnedCorpses;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Brackets a player's whole death, so a player killed by their own Hunter is left as a skinned corpse holding
 * everything they dropped. All of {@code die}, not just {@code dropAllDeathLoot}: accessory and backpack mods drop
 * their slots from death handlers that run outside the vanilla drop step.
 */
@Mixin(ServerPlayer.class)
public abstract class MixinServerPlayer_HunterCorpse {

    @Inject(method = "die", at = @At("HEAD"))
    private void avp_predator$beginHunterCorpse(DamageSource source, CallbackInfo callback) {
        var player = (ServerPlayer) (Object) this;
        SkinnedCorpses.beginPlayerDeath(player.serverLevel(), player, source);
    }

    @Inject(method = "die", at = @At("RETURN"))
    private void avp_predator$finishHunterCorpse(DamageSource source, CallbackInfo callback) {
        var player = (ServerPlayer) (Object) this;
        SkinnedCorpses.finishPlayerDeath(player.serverLevel(), player);
    }
}
