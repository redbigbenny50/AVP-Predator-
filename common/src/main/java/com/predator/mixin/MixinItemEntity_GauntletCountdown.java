package com.predator.mixin;

import com.predator.common.gameplay.gauntlet.destruct.GauntletSelfDestruct;
import com.predator.common.registry.init.item.PredatorItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A counting gauntlet dropped on the ground keeps counting and goes off where it lies. Item entities have no item tick,
 * so this is the hook that reaches the stack; it keeps the position and sound current and detonates on time (the
 * registry's backstop would fire it anyway).
 */
@Mixin(ItemEntity.class)
public abstract class MixinItemEntity_GauntletCountdown {

    @Inject(method = "tick", at = @At("HEAD"))
    private void avp_predator$tickGauntletCountdown(CallbackInfo callback) {
        var self = (ItemEntity) (Object) this;
        var stack = self.getItem();

        if (
            !(self.level() instanceof ServerLevel level) || !stack.is(PredatorItems.GAUNTLET.get()) || !GauntletSelfDestruct.isCounting(
                stack
            )
        ) {
            return;
        }

        GauntletSelfDestruct.observe(level, stack, self.position(), self::discard);

        // The dropped gauntlet glows (seen through walls) while it counts, and stops when it does not.
        self.setGlowingTag(!self.isRemoved() && GauntletSelfDestruct.isCounting(stack));
    }
}
