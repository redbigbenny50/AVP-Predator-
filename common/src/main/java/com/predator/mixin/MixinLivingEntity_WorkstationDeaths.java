package com.predator.mixin;

import com.predator.common.gameplay.workstation.bounty.Bounties;
import com.predator.common.gameplay.workstation.spirit.PetSpirits;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The workstation abilities that start at a death: a dying pet leaves its Pet Totem with its gear, and a player's kill
 * counts toward their Bounty Map. At the HEAD of {@code dropAllDeathLoot}, once death is certain and before any
 * equipment drops, so the pet's gear moves into the totem instead of dropping.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_WorkstationDeaths {

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    private void avp_predator$workstationDeaths(ServerLevel level, DamageSource source, CallbackInfo ci) {
        var self = (LivingEntity) (Object) this;
        PetSpirits.onDeath(level, self);

        if (source.getEntity() instanceof ServerPlayer player && player != self) {
            Bounties.onKill(player, self);
        }
    }
}
