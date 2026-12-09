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
 * Keeps a victim bound to the sacrificial altar lying on it (see SacrificeBinding): the altar counts as its bed, it is
 * never woken except by release, and {@code setPosToBed} lays it along the lid instead of on the block centre.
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

    /** A hit, an explosion or a hugger's lunge must not slide a bound victim off the lid. */
    @Inject(method = "knockback", at = @At("HEAD"), cancellable = true)
    private void avp_predator$boundNotKnockedOff(double strength, double x, double z, CallbackInfo callback) {
        if (SacrificeBinding.isBound((LivingEntity) (Object) this)) {
            callback.cancel();
        }
    }

    /** Nor shoved off by mobs or players crowding the altar. */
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

    /**
     * A sleeper on an altar has no bed direction, on every loader, so it is drawn by its own body yaw (which
     * SacrificeBinding.layOut turns to the altar). NeoForge answers UP for a non-bed, which laid the body head-west off
     * the altar. Checked by the block, not the bound tag: this is asked by the renderer, and tags aren't synced.
     */
    @Inject(method = "getBedOrientation", at = @At("HEAD"), cancellable = true)
    private void avp_predator$altarIsNoBed(CallbackInfoReturnable<net.minecraft.core.Direction> callback) {
        var self = (LivingEntity) (Object) this;
        var bed = self.getSleepingPos().orElse(null);

        if (
            bed != null
                && self.level().getBlockState(bed).getBlock() instanceof com.predator.common.gameplay.wright.piece.SacrificialAltarBlock
        ) {
            callback.setReturnValue(null);
        }
    }
}
