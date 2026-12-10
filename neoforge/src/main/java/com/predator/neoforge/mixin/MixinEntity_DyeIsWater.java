package com.predator.neoforge.mixin;

import com.predator.neoforge.fluid.NeoForgeDyeFluids;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dye liquid counts as water for an entity, as on Fabric (where the dye fluids are in the water tag). NeoForge asks for
 * the water FluidType, and dye has its own, so a cloak stayed on and mud stayed on in dye on NeoForge only. Its physics
 * already match water through its FluidType.
 */
@Mixin(Entity.class)
public abstract class MixinEntity_DyeIsWater {

    @Inject(method = "isInWater", at = @At("RETURN"), cancellable = true)
    private void avp_predator$dyeIsWater(CallbackInfoReturnable<Boolean> callback) {
        if (!callback.getReturnValueZ() && ((Entity) (Object) this).isInFluidType((type, height) -> NeoForgeDyeFluids.isDye(type))) {
            callback.setReturnValue(true);
        }
    }
}
