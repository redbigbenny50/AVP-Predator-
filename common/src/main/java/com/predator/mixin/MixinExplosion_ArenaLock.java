package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaManager;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nov 8 - an explosion leaves a fighting arena's blocks (and its altar and totems) standing. Inert until a fight runs.
 */
@Mixin(Explosion.class)
public abstract class MixinExplosion_ArenaLock {

    @Shadow
    @Final
    private Level level;

    @Inject(method = "finalizeExplosion", at = @At("HEAD"))
    private void avp_predator$arenaLock(boolean spawnParticles, CallbackInfo ci) {
        if (!level.isClientSide) {
            ((Explosion) (Object) this).getToBlow().removeIf(pos -> ArenaManager.locked(level, pos));
        }
    }
}
