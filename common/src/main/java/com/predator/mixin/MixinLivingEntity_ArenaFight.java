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
 * Nov 8 - the arena's rules on living things.
 * <ul>
 * <li>A fighter never dies: the killing blow is caught where vanilla checks for a totem (before the totem is used) and
 * {@link ArenaFights#rescue} takes them out of the fight instead. [stated] "death in the arena doesnt count".</li>
 * <li>Arena mobs drop no items and no experience.</li>
 * <li>Arena mobs never hurt each other (MobArena's monster-infight off), so a stray arrow cannot clear a round.</li>
 * </ul>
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

        // [stated] "No one can fire or attack from outside the border and those inside cant attack outside": the one
        // who caused it (an arrow's shooter, not the arrow) and the one hurt must be on the same side of a fighting
        // arena's border. Free when no fight is running anywhere.
        if (!self.level().isClientSide && ArenaFights.acrossBorder(self.level(), attacker, self)) {
            cir.setReturnValue(false);
        }
    }
}
