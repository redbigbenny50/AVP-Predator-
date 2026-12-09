package com.predator.mixin;

import com.predator.common.gameplay.item.combistick.CombiStickItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lengthens the swing animation while an extended combi stick is held. {@code getCurrentSwingDuration()} is a flat 6
 * ticks (only haste and mining fatigue change it); ATTACK_SPEED only sets the cooldown between swings, so this is the
 * dial that makes the stab slower.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_CombiStickSwingDuration {

    /**
     * Swing length in ticks while the combi stick is extended (vanilla is 6). Keep CombiStickDelayedStrike in step. Not
     * final, so it hot-swaps.
     */
    private static int AVP_COMBI_SWING_TICKS = 20;

    @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
    private void avp_predator$slowCombiStickSwing(CallbackInfoReturnable<Integer> callback) {
        if ((Object) this instanceof Player player && CombiStickItem.isExtendedInHand(player)) {
            callback.setReturnValue(AVP_COMBI_SWING_TICKS);
        }
    }
}
