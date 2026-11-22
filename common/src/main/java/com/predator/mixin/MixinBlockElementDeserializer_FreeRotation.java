package com.predator.mixin;

import com.google.gson.JsonObject;
import com.predator.client.render.block.FreeElementRotations;
import net.minecraft.client.renderer.block.model.BlockElementRotation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 20 - a block model element with an {@value FreeElementRotations#KEY} object turns by any angle (vanilla's own
 * reader only allows one axis at -45/-22.5/22.5/45). See {@link FreeElementRotations}.
 */
@Mixin(targets = "net.minecraft.client.renderer.block.model.BlockElement$Deserializer")
public abstract class MixinBlockElementDeserializer_FreeRotation {

    @Inject(method = "getRotation", at = @At("HEAD"), cancellable = true)
    private void avp_predator$freeRotation(JsonObject json, CallbackInfoReturnable<BlockElementRotation> cir) {
        if (json.has(FreeElementRotations.KEY)) {
            cir.setReturnValue(FreeElementRotations.read(json.getAsJsonObject(FreeElementRotations.KEY)));
        }
    }
}
