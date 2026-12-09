package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaFights;
import com.predator.common.gameplay.arena.ArenaManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Blocks inside, above and below a fighting arena cannot be destroyed by mobs either (a zombie at a door, a wither's
 * body). Players are stopped earlier by their own lock. Free when no fight is running anywhere.
 */
@Mixin(Level.class)
public abstract class MixinLevel_ArenaLock {

    @Inject(
        method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z", at = @At("HEAD"), cancellable = true
    )
    private void avp_predator$arenaLock(BlockPos pos, boolean drop, Entity breaker, int recursion, CallbackInfoReturnable<Boolean> cir) {
        var level = (Level) (Object) this;

        if (
            breaker != null && !(breaker instanceof Player) && !level.isClientSide && ArenaFights.anyFight() && ArenaManager.locked(
                level,
                pos
            )
        ) {
            cir.setReturnValue(false);
        }
    }
}
