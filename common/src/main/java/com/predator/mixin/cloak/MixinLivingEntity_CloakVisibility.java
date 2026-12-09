package com.predator.mixin.cloak;

import com.predator.common.gameplay.cloak.PredatorCloak;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The AI half of the cloak: {@code TargetingConditions#test} scales follow range by {@code getVisibilityPercent}, so
 * returning zero means no mob using vanilla targeting can acquire a concealed wearer. Not vanilla's invisibility path,
 * which leaves armoured wearers visible. Exempt: mobs in {@code avp_predator:cloak_immune}, and a wearer whose field is
 * shorted by water or rain ({@link PredatorCloak#isConcealed}). Sculk hears vibrations regardless.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_CloakVisibility {

    @Inject(method = "getVisibilityPercent", at = @At("RETURN"), cancellable = true)
    private void predator$hideCloakedFromTargeting(
        @Nullable Entity lookingEntity,
        CallbackInfoReturnable<Double> cir
    ) {
        if (PredatorCloak.isImmune(lookingEntity)) {
            return;
        }

        var self = LivingEntity.class.cast(this);

        if (PredatorCloak.isConcealed(self)) {
            cir.setReturnValue(0.0);
        }
    }
}
