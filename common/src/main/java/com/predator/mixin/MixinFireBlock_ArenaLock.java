package com.predator.mixin;

import com.predator.common.gameplay.arena.ArenaFights;
import com.predator.common.gameplay.arena.ArenaManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fire burns blocks away with removeBlock, which the level-wide arena lock never sees. So while a fight runs, fire next
 * to a locked block that can burn goes out on its next tick instead of burning it: a blaze's fireball cannot burn a
 * fighting arena's walls. Hooked on the tick because the burn-out method's arguments differ between the loaders.
 */
@Mixin(FireBlock.class)
public abstract class MixinFireBlock_ArenaLock {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void avp_predator$arenaLock(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        // Every fire block in the world ticks here: with no fight anywhere this is one boolean check.
        if (!ArenaFights.anyFight()) {
            return;
        }

        // Fire only burns its six neighbours; one that is locked and can catch fire puts this fire out. Decorative
        // fire with nothing of the arena's to burn (netherrack in a brazier) keeps burning.
        for (var direction : Direction.values()) {
            var neighbour = pos.relative(direction);

            if (ArenaManager.locked(level, neighbour) && level.getBlockState(neighbour).ignitedByLava()) {
                level.removeBlock(pos, false);
                ci.cancel();

                return;
            }
        }
    }
}
