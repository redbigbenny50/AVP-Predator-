package com.predator.mixin;

import com.predator.common.gameplay.clan.ClanRepEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nov 29 - clan reputation from kills (ClanRepEvents). At the start of {@code dropAllDeathLoot}, as the workstation
 * deaths do: it runs once death is certain, whatever the doMobLoot rule says.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_ClanRep {

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    private void avp_predator$clanRep(ServerLevel level, DamageSource source, CallbackInfo callback) {
        ClanRepEvents.onDeath(level, (LivingEntity) (Object) this, source);
    }
}
