package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nothing is placed or poured inside a fighting arena's border either (blocks, buckets, flint and steel): vanilla asks
 * {@code mayUseItemAt} before every such use. Inert until a fight runs.
 */
@Mixin(Player.class)
public abstract class MixinPlayer_ArenaLock {

    @Inject(method = "mayUseItemAt", at = @At("RETURN"), cancellable = true)
    private void avp_predator$arenaLock(BlockPos pos, Direction face, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        var self = (Player) (Object) this;

        if (
            cir.getReturnValueZ() && !self.level().isClientSide && (ArenaManager.lockedForPlayer(self.level(), pos) || ArenaManager
                .lockedForPlayer(
                    self.level(),
                    pos.relative(face)
                ))
        ) {
            cir.setReturnValue(false);
        }
    }
}
