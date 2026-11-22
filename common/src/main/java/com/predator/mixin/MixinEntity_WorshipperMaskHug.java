package com.predator.mixin;

import com.predator.common.gameplay.entity.living.worshipper.WorshipperEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 8 - [stated] a facehugger trying to hug a worshipper in a mask breaks the mask instead, sparing them that once;
 * the next hug gets them.
 * <p>
 * Every route a hugger has onto a face ends in vanilla's {@code Entity.startRiding(Entity, boolean)} - avp_alien's
 * {@code Parasite.startRiding} calls it through {@code super}, and Gigeresque's facehuggers ride their host too. Caught
 * here, on Minecraft's own class, so it is remapped like any other vanilla target on both loaders and names nothing
 * from avp_alien or Gigeresque: the hugger is recognised by entity tag / id inside
 * {@link WorshipperEntity#tryBlockHug}.
 * </p>
 * <p>
 * ⚠ Replaces the earlier pseudo-mixin on avp_alien's {@code Parasite.startRiding}: that method is an override of a
 * vanilla method, so on Fabric its name is remapped, and a remap-off pseudo target could never have found it.
 * </p>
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
