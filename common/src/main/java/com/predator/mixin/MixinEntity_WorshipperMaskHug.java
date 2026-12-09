package com.predator.mixin;

import com.predator.common.gameplay.entity.living.worshipper.WorshipperEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A facehugger trying to hug a masked worshipper breaks the mask instead, once. Every hugger route onto a face ends in
 * vanilla's {@code Entity.startRiding(Entity, boolean)} (avp_alien's Parasite and Gigeresque's huggers both ride their
 * host), so it is caught on that vanilla method, which remaps on both loaders; the hugger is recognised by entity tag
 * or id in {@link WorshipperEntity#tryBlockHug}.
 */
@Mixin(Entity.class)
public abstract class MixinEntity_WorshipperMaskHug {

    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z", at = @At("HEAD"), cancellable = true)
    private void avp_predator$maskTakesTheHug(Entity vehicle, boolean force, CallbackInfoReturnable<Boolean> cir) {
        if (vehicle instanceof WorshipperEntity worshipper && worshipper.tryBlockHug((Entity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
