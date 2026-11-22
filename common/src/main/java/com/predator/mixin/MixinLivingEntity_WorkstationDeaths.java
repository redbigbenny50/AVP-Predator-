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
 * Nov 8 - the two workstation abilities that start at a death:
 * <ul>
 * <li>Spirit binding: a dying pet leaves its Pet Totem, and its gear moves into it.</li>
 * <li>Bounties: a kill by a player counts toward their Bounty Map.</li>
 * </ul>
 * ⚠ At the HEAD of {@code dropAllDeathLoot}, not of {@code die}: it only runs once death is certain (NeoForge's death
 * event can cancel {@code die} itself), and it runs BEFORE any equipment or inventory drops - so the pet's gear is
 * moved into the totem rather than dropped as well.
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
