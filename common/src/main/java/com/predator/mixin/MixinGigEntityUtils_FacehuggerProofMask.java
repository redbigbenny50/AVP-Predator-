package com.predator.mixin;

import com.predator.common.registry.tag.PredatorItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gigeresque facehuggers ignore a host wearing a helmet in {@link PredatorItemTags#FACEHUGGER_PROOF_HELMETS} (the
 * yautja bio-mask). {@code GigEntityUtils.faceHuggerTest} is the one place Gigeresque decides whether a facehugger may
 * take a host. {@code @Pseudo} with remap off, since Gigeresque is optional and the method is its own; the other AVP
 * mods inject here for their own masks too.
 */
@Pseudo
@Mixin(targets = "mods.cybercat.gigeresque.common.util.GigEntityUtils", remap = false)
public abstract class MixinGigEntityUtils_FacehuggerProofMask {

    @Inject(method = "faceHuggerTest", at = @At("RETURN"), cancellable = true, remap = false)
    private static void avp_predator$ignoreMaskedHost(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && target.getItemBySlot(EquipmentSlot.HEAD).is(PredatorItemTags.FACEHUGGER_PROOF_HELMETS)) {
            cir.setReturnValue(false);
        }
    }
}
