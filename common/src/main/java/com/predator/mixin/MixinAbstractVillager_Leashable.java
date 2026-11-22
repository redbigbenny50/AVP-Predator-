package com.predator.mixin;

import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 9 - villagers take a lead, so they can be led to a sarcophagus and bound ([stated] "Also vanilla villagers (needs
 * leads enabled for them)"). Vanilla's AbstractVillager refuses every lead; only true villagers are let through -
 * wandering traders stay as they were.
 */
@Mixin(AbstractVillager.class)
public abstract class MixinAbstractVillager_Leashable {

    @Inject(method = "canBeLeashed", at = @At("HEAD"), cancellable = true)
    private void avp_predator$villagersTakeLeads(CallbackInfoReturnable<Boolean> callback) {
        if ((Object) this instanceof Villager villager && !villager.isLeashed()) {
            callback.setReturnValue(true);
        }
    }
}
