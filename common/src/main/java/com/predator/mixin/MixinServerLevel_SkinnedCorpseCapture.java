package com.predator.mixin;

import com.predator.common.gameplay.hunt.SkinnedCorpses;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While a skinned-corpse capture is armed (see {@link SkinnedCorpses}), dropped items go into the corpse instead of the
 * world. Every death-drop route ends here, including avp_human's marine inventory and NeoForge's post-event re-add.
 * Outside a capture this is one ThreadLocal read.
 */
@Mixin(ServerLevel.class)
public abstract class MixinServerLevel_SkinnedCorpseCapture {

    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void avp_predator$captureCorpseDrop(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        if (SkinnedCorpses.tryCapture(entity)) {
            callback.setReturnValue(true);
        }
    }
}
