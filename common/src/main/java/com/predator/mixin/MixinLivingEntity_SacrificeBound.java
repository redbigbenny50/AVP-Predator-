package com.predator.mixin;

import com.predator.common.gameplay.sacrifice.SacrificeBinding;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 9 - keeps a victim bound to the sacrificial altar lying on it (see SacrificeBinding).
 * <p>
 * Vanilla treats a sleeper whose sleeping block is not a bed as woken every tick (checkBedExists), wakes any sleeper
 * that is hurt (stopSleeping), and on binding and every reload moves a sleeper onto the bed block's centre
 * (setPosToBed). For a bound victim: the sarcophagus counts, it cannot be woken except by releasing it (which removes
 * the tag first), and it is laid out along the lid instead.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_SacrificeBound {

    @Inject(method = "checkBedExists", at = @At("HEAD"), cancellable = true)
    private void avp_predator$sarcophagusCounts(CallbackInfoReturnable<Boolean> callback) {
        if (SacrificeBinding.isBound((LivingEntity) (Object) this)) {
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "stopSleeping", at = @At("HEAD"), cancellable = true)
    private void avp_predator$boundStaysDown(CallbackInfo callback) {
        if (SacrificeBinding.isBound((LivingEntity) (Object) this)) {
            callback.cancel();
        }
    }

    /** Nov 9 audit - a hit, an explosion or a hugger's lunge must not slide a bound victim off the lid. */
    @Inject(method = "knockback", at = @At("HEAD"), cancellable = true)
    private void avp_predator$boundNotKnockedOff(double strength, double x, double z, CallbackInfo callback) {
        if (SacrificeBinding.isBound((LivingEntity) (Object) this)) {
            callback.cancel();
        }
    }

    /** Nov 9 audit - nor shoved off by mobs or players crowding the altar. */
    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private void avp_predator$boundNotPushed(CallbackInfoReturnable<Boolean> callback) {
        if (SacrificeBinding.isBound((LivingEntity) (Object) this)) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "setPosToBed", at = @At("HEAD"), cancellable = true)
    private void avp_predator$layOnSarcophagus(BlockPos pos, CallbackInfo callback) {
        var self = (LivingEntity) (Object) this;

        if (SacrificeBinding.isBound(self) && SacrificeBinding.layOut(self, pos)) {
            callback.cancel();
        }
    }
}
