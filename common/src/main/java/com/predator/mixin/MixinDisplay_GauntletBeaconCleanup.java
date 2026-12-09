package com.predator.mixin;

import com.predator.common.gameplay.block.entity.GauntletBlockEntity;
import com.predator.common.gameplay.gauntlet.destruct.GauntletBeacon;
import com.predator.common.gameplay.gauntlet.destruct.GauntletSelfDestruct;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Removes stranded self-destruct beacons ({@link GauntletBeacon}, a vanilla item display). When a backstop detonation
 * force-loads a chunk, its entities arrive after its blocks, so the block entity's clean-up can miss the display. So
 * every half second a display with the beacon tag checks that a counting gauntlet still sits on its block (or the block
 * below, for older markers) and removes itself if not. Displays without the tag are never touched.
 */
@Mixin(Display.class)
public abstract class MixinDisplay_GauntletBeaconCleanup {

    private static final int CHECK_INTERVAL = 10;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void avp_predator$dropStrayGauntletBeacon(CallbackInfo callback) {
        var self = (Display) (Object) this;

        if (!(self instanceof Display.ItemDisplay) || !(self.level() instanceof ServerLevel level)) {
            return;
        }
        if (self.tickCount % CHECK_INTERVAL != 0 || !self.getTags().contains(GauntletBeacon.TAG)) {
            return;
        }

        var pos = self.blockPosition();
        if (isCountingGauntlet(level, pos) || isCountingGauntlet(level, pos.below())) {
            return;
        }

        self.discard();
        callback.cancel();
    }

    private static boolean isCountingGauntlet(ServerLevel level, net.minecraft.core.BlockPos pos) {
        return level.getBlockEntity(pos) instanceof GauntletBlockEntity gauntlet
            && !gauntlet.getGauntlet().isEmpty()
            && GauntletSelfDestruct.isCounting(gauntlet.getGauntlet());
    }
}
