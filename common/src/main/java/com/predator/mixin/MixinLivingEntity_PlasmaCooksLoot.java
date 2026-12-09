package com.predator.mixin;

import com.predator.common.gameplay.item.PlasmaDamage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A mob killed by plasma drops cooked food. Vanilla cooks drops when the mob is on fire at death, but plasma sets fire
 * after the damage, so a killing blow left it unburnt. Just before the loot rolls, a plasma kill marks the mob as
 * burning and vanilla's own rule cooks every cookable drop. Fire-immune mobs are left alone.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_PlasmaCooksLoot {

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    private void avp_predator$plasmaCooksLoot(ServerLevel level, DamageSource source, CallbackInfo callback) {
        var self = (LivingEntity) (Object) this;

        if (PlasmaDamage.isPlasma(source) && !self.fireImmune() && self.getRemainingFireTicks() <= 0) {
            self.setRemainingFireTicks(20);
        }
    }
}
