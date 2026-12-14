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
 * Blocks inside, above and below a fighting arena cannot be destroyed by mobs either, where the mob breaks them through
 * destroyBlock (a wither's body, a ravager), nor by breaks that name no breaker at all (a yautja climbing through, a
 * plasma bolt burning leaves). Breaks through BLib's progress manager (acid, digging mobs, gunfire) are refused by the
 * arena's BLib block lock before they start. A zombie breaking a door and fire burning a block remove the block
 * directly, so those have their own locks (MixinBreakDoorGoal_ArenaLock, MixinFireBlock_ArenaLock). Players are stopped
 * earlier by their own lock. Free when no fight is running anywhere.
 */
@Mixin(Level.class)
public abstract class MixinLevel_ArenaLock {

    @Inject(
        method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z", at = @At("HEAD"), cancellable = true
    )
    private void avp_predator$arenaLock(BlockPos pos, boolean drop, Entity breaker, int recursion, CallbackInfoReturnable<Boolean> cir) {
        var level = (Level) (Object) this;

        if (
            !(breaker instanceof Player) && !level.isClientSide && ArenaFights.anyFight() && ArenaManager.locked(
                level,
                pos
            )
        ) {
            cir.setReturnValue(false);
        }
    }
}
