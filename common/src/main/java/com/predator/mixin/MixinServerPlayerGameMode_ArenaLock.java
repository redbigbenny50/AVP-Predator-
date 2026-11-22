package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 8 - [stated] "Blocks inside above and below the arena cannot be destroyed during the fight": a player's break
 * inside a fighting arena's border (any height) does nothing, as in adventure mode. Inert until a fight runs.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class MixinServerPlayerGameMode_ArenaLock {

    @Shadow
    protected ServerLevel level;

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void avp_predator$arenaLock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (ArenaManager.locked(level, pos)) {
            cir.setReturnValue(false);
        }
    }
}
