package com.predator.mixin;

import com.predator.common.gameplay.shackle.Shackles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nov 29 - Veritanium Shackles on LivingEntity: the shackles drop when a bound mob dies, and bound legs stay still. */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_Shackles {

    /**
     * At the start of the death drops, so the shackles drop whatever the doMobLoot rule says - they are the player's.
     */
    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    private void avp_predator$dropShackles(ServerLevel level, DamageSource source, CallbackInfo callback) {
        if ((Object) this instanceof Mob mob) {
            Shackles.onDeathDrops(mob);
        }
    }

    /**
     * A bound mob shuffles along on a lead without striding: its walk animation settles to rest instead of swinging, so
     * its legs stay inside the leg bands. Both sides (the client reads the state the server sent).
     */
    @Inject(method = "calculateEntityAnimation", at = @At("HEAD"), cancellable = true)
    private void avp_predator$boundMobsDoNotStride(boolean includeHeight, CallbackInfo callback) {
        var self = (LivingEntity) (Object) this;

        if (self instanceof Mob && Shackles.isShackled(self)) {
            self.walkAnimation.update(0.0F, 0.4F);
            callback.cancel();
        }
    }
}
