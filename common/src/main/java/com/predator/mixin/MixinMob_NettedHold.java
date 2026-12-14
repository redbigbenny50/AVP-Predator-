package com.predator.mixin;

import com.predator.common.gameplay.net.NetEscape;
import com.predator.common.gameplay.net.NettedMob;
import com.predator.common.gameplay.net.PredatorNet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Everything a netted mob is and does, carried on the mob. Not {@code setNoAi}: that makes vanilla zero the mob's
 * movement every tick, so it could not be shoved or struggle; cancelling {@code serverAiStep} suspends the AI but keeps
 * normal movement (avp_alien does the same for incapacitated royals). State is saved in the mob's NBT and driven from
 * its own tick, so it survives restarts and there is no global list to scan.
 */
@Mixin(Mob.class)
public abstract class MixinMob_NettedHold implements NettedMob {

    @Unique
    private boolean avp_predator$netted;

    @Unique
    private boolean avp_predator$captured;

    @Unique
    private int avp_predator$failedRolls;

    @Unique
    private long avp_predator$nextRollTime;

    /** Not saved: whether the GOAP agent has been switched off since this mob was loaded. */
    @Unique
    private boolean avp_predator$agentHeld;

    @Override
    public boolean avp_predator$isNetted() {
        return avp_predator$netted;
    }

    @Override
    public void avp_predator$setNetted(boolean netted) {
        this.avp_predator$netted = netted;
    }

    @Override
    public boolean avp_predator$isCaptured() {
        return avp_predator$captured;
    }

    @Override
    public void avp_predator$setCaptured(boolean captured) {
        this.avp_predator$captured = captured;
    }

    @Override
    public int avp_predator$getFailedRolls() {
        return avp_predator$failedRolls;
    }

    @Override
    public void avp_predator$setFailedRolls(int rolls) {
        this.avp_predator$failedRolls = rolls;
    }

    @Override
    public long avp_predator$getNextRollTime() {
        return avp_predator$nextRollTime;
    }

    @Override
    public void avp_predator$setNextRollTime(long time) {
        this.avp_predator$nextRollTime = time;
    }

    /** Sensing, targeting, attacks and item use all suspended; the body still moves and can be pushed. */
    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void avp_predator$nettedMobsDoNotAct(CallbackInfo callback) {
        if (avp_predator$netted) {
            callback.cancel();
        }
    }

    /**
     * The per-mob cost of being netted: clamp the walk inputs, and on the roll tick struggle and roll, or once captured
     * twitch weakly. Two field reads for a mob that is not netted.
     */
    @Inject(method = "tick", at = @At("TAIL"))
    private void avp_predator$tickNet(CallbackInfo callback) {
        if (!avp_predator$netted) {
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

        if (!(self.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        // BLib does not save the GOAP agent's off switch, so after a load a netted mob would fight back. Hold it again
        // at once after a load, then once a second.
        if (!avp_predator$agentHeld || self.tickCount % 20 == 0) {
            avp_predator$agentHeld = com.predator.common.gameplay.shackle.Shackles.holdAgent(self);
        }

        var now = serverLevel.getGameTime();

        // A roll more than one interval away is a stale time (saved under another world's clock) and would never come;
        // reset.
        if (avp_predator$nextRollTime - now > NetEscape.ROLL_INTERVAL_TICKS) {
            avp_predator$nextRollTime = now + NetEscape.ROLL_INTERVAL_TICKS;
        }

        if (now < avp_predator$nextRollTime) {
            return;
        }

        avp_predator$nextRollTime = now + NetEscape.ROLL_INTERVAL_TICKS;
        PredatorNet.onStruggleTick(self);
    }

    /** A netted mob can be leashed even if vanilla would refuse, so a captured one can be hauled home. */
    @Inject(method = "canBeLeashed", at = @At("HEAD"), cancellable = true)
    private void avp_predator$nettedCanBeLed(CallbackInfoReturnable<Boolean> callback) {
        if (avp_predator$netted) {
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void avp_predator$saveNet(CompoundTag tag, CallbackInfo callback) {
        if (avp_predator$netted) {
            tag.putBoolean("AvpNetted", true);
            tag.putBoolean("AvpNetCaptured", avp_predator$captured);
            tag.putInt("AvpNetFailedRolls", avp_predator$failedRolls);
            tag.putLong("AvpNetNextRoll", avp_predator$nextRollTime);

            if (com.predator.common.gameplay.net.PredatorNet.wasAlreadyNoAi((net.minecraft.world.entity.Mob) (Object) this)) {
                tag.putBoolean("AvpNetWasNoAi", true);
            }
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void avp_predator$loadNet(CompoundTag tag, CallbackInfo callback) {
        avp_predator$netted = tag.getBoolean("AvpNetted");
        avp_predator$agentHeld = false;
        avp_predator$captured = tag.getBoolean("AvpNetCaptured");
        avp_predator$failedRolls = tag.getInt("AvpNetFailedRolls");
        avp_predator$nextRollTime = tag.getLong("AvpNetNextRoll");

        if (avp_predator$netted && tag.getBoolean("AvpNetWasNoAi")) {
            com.predator.common.gameplay.net.PredatorNet.markWasAlreadyNoAi((net.minecraft.world.entity.Mob) (Object) this);
        }
    }
}
