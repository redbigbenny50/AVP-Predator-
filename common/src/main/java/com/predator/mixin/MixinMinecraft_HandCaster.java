package com.predator.mixin;

import com.predator.client.handcaster.HandCasterClient;
import com.predator.client.shouldercaster.ShoulderCasterClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The hand caster owns the left click while held: vanilla's attack and block breaking are off and the trigger is read
 * once a tick (HandCasterClient). The shoulder caster's trigger and target tick here too; with the helmet on, middle
 * mouse switches targets instead of picking blocks; and vanilla's held-use repeat is skipped while charging
 * (ShoulderCasterClient).
 */
@Mixin(Minecraft.class)
public abstract class MixinMinecraft_HandCaster {

    @Shadow
    @Nullable
    public LocalPlayer player;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void avp_predator$handCasterNoAttack(CallbackInfoReturnable<Boolean> cir) {
        if (HandCasterClient.isHolding(player)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void avp_predator$handCasterNoMining(boolean leftClick, CallbackInfo ci) {
        // Not while viewing through another entity: avp_human's turret camera reads its trigger here and cancels
        // itself.
        if (HandCasterClient.isHolding(player) && ((Minecraft) (Object) this).getCameraEntity() == player) {
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void avp_predator$handCasterTrigger(CallbackInfo ci) {
        HandCasterClient.clientTick((Minecraft) (Object) this);
        ShoulderCasterClient.clientTick((Minecraft) (Object) this);
        // Replays a combi stick block strike deferred until its thrust lands; nothing called this, so it never fired.
        com.predator.client.input.CombiStickDelayedBlockStrike.tick();
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void avp_predator$shoulderCasterNoRepeat(CallbackInfo ci) {
        if (ShoulderCasterClient.holdsTrigger(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "pickBlock", at = @At("HEAD"), cancellable = true)
    private void avp_predator$shoulderCasterSwitchTarget(CallbackInfo ci) {
        if (ShoulderCasterClient.ownsMiddleMouse(player)) {
            ShoulderCasterClient.cycleTarget();
            ci.cancel();
        }
    }
}
