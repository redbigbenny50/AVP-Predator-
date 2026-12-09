package com.predator.mixin;

import com.predator.client.input.NetStruggleInputHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drives the mash input for the net struggle.
 * <p>
 * Same injection point as avp_alien's own struggle (HEAD of {@code handleKeybinds}); only one can apply at a time.
 */
@Mixin(Minecraft.class)
public abstract class MixinMinecraft_NetStruggle {

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void avp_predator$handleNetStruggleInput(CallbackInfo callback) {
        NetStruggleInputHandler.handle((Minecraft) (Object) this);
    }
}
