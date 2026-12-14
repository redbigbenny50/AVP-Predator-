package com.predator.mixin;

import com.predator.common.gameplay.shackle.ShackledMob;
import com.predator.common.gameplay.shackle.Shackles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Everything a shackled mob is and does, carried on the mob (like the net's MixinMob_NettedHold): no AI step, no
 * walking of its own, can be led, never despawns, cannot strike, and is bound or freed before its own interaction runs.
 * One field read for an unbound mob.
 */
@Mixin(Mob.class)
public abstract class MixinMob_ShackledHold implements ShackledMob {

    @Unique
    private boolean avp_predator$shackled;

    /** Not saved: whether the GOAP agent has been switched off since this mob was loaded. */
    @Unique
    private boolean avp_predator$agentHeld;

    @Override
    public boolean avp_predator$isShackled() {
        return avp_predator$shackled;
    }

    @Override
    public void avp_predator$setShackled(boolean shackled) {
        this.avp_predator$shackled = shackled;
    }

    /** Sensing, targeting, goals and attacks suspended; the body still moves, so a lead or chain pulls it. */
    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void avp_predator$shackledMobsDoNotAct(CallbackInfo callback) {
        if (avp_predator$shackled) {
            callback.cancel();
        }
    }

    /** Bound mobs don't move on their own: the walk inputs are held at zero. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void avp_predator$tickShackles(CallbackInfo callback) {
        if (!avp_predator$shackled) {
            return;
        }

        var self = (Mob) (Object) this;
        self.xxa = 0.0F;
        self.zza = 0.0F;
        self.setSpeed(0.0F);

        // Its AI is held, so its look control never levels its head: without this it kept looking wherever it last
        // looked (often straight up at something it was fighting).
        if (!self.level().isClientSide) {
            com.predator.common.gameplay.shackle.HeldHeadLeveling.levelHead(self);
        }

        // The GOAP agent's off switch isn't saved, and other code (avp_alien's restoreFreedom) turns it back on, so
        // hold it again right after a load and then once a second.
        if (!self.level().isClientSide && (!avp_predator$agentHeld || self.tickCount % 20 == 0)) {
            avp_predator$agentHeld = Shackles.holdAgent(self);
        }
    }

    /** Anything bound can be led, even a mob vanilla would refuse a lead. */
    @Inject(method = "canBeLeashed", at = @At("HEAD"), cancellable = true)
    private void avp_predator$shackledCanBeLed(CallbackInfoReturnable<Boolean> callback) {
        if (avp_predator$shackled) {
            callback.setReturnValue(true);
        }
    }

    /** Never despawns, not even a monster on peaceful, which persistence alone would not save. */
    @Inject(method = "checkDespawn", at = @At("HEAD"), cancellable = true)
    private void avp_predator$shackledNeverDespawn(CallbackInfo callback) {
        if (avp_predator$shackled) {
            callback.cancel();
        }
    }

    /** Bound mobs can't attack. */
    @Inject(method = "doHurtTarget", at = @At("HEAD"), cancellable = true)
    private void avp_predator$shackledCannotStrike(Entity target, CallbackInfoReturnable<Boolean> callback) {
        if (avp_predator$shackled) {
            callback.setReturnValue(false);
        }
    }

    /** Bind with the shackles, or free with a sneaking empty-handed right-click, before the mob's own interaction. */
    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void avp_predator$shackleInteract(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> callback) {
        var result = Shackles.interact((Mob) (Object) this, player, hand);

        if (result != null) {
            callback.setReturnValue(result);
        }
    }

    /** A bound mob that becomes another mob stays bound. */
    @Inject(method = "convertTo", at = @At("RETURN"))
    private <T extends Mob> void avp_predator$shackledStaysBound(
        EntityType<T> type,
        boolean transferInventory,
        CallbackInfoReturnable<T> callback
    ) {
        if (avp_predator$shackled) {
            Shackles.onConverted((Mob) (Object) this, callback.getReturnValue());
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void avp_predator$saveShackles(CompoundTag tag, CallbackInfo callback) {
        if (avp_predator$shackled) {
            tag.putBoolean("AvpShackled", true);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void avp_predator$loadShackles(CompoundTag tag, CallbackInfo callback) {
        avp_predator$shackled = tag.getBoolean("AvpShackled");
        avp_predator$agentHeld = false;
    }
}
