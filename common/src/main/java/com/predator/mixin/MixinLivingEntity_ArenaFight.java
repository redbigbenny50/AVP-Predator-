package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaFightState;
import com.predator.common.gameplay.arena.ArenaFights;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The arena's rules on living things: a fighter's killing blow is caught at the totem check and
 * {@link ArenaFights#rescue} takes them out instead; arena mobs drop nothing and never hurt each other.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_ArenaFight {

    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
    private void avp_predator$arenaRescue(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerPlayer player && ArenaFightState.isFighting(player)) {
            ArenaFights.rescue(player);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
    private void avp_predator$arenaNoLoot(ServerLevel level, DamageSource source, CallbackInfo ci) {
        if (ArenaFights.isArenaMob((Entity) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "dropExperience", at = @At("HEAD"), cancellable = true)
    private void avp_predator$arenaNoExperience(Entity killer, CallbackInfo ci) {
        var self = (Entity) (Object) this;

        // Arena mobs drop none; nor does a fighter who dies outright (their experience is restored from storage when
        // they are back - dropping it as well would double it).
        if (ArenaFights.isArenaMob(self) || self instanceof ServerPlayer player && ArenaFightState.isFighting(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void avp_predator$arenaNoInfighting(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        var attacker = source.getEntity();
        var self = (LivingEntity) (Object) this;

        if (attacker == null || attacker == self) {
            return;
        }

        if (ArenaFights.isArenaMob(attacker) && ArenaFights.isArenaMob(self)) {
            cir.setReturnValue(false);
            return;
        }

        // No attacks across a fighting arena's border: the attacker (an arrow's shooter) and the victim must be on the
        // same side. Free when no fight is running.
        if (!self.level().isClientSide && ArenaFights.acrossBorder(self.level(), attacker, self)) {
            cir.setReturnValue(false);
        }
    }
}
