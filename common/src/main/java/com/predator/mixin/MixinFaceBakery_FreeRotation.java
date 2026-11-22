package com.predator.mixin;

import com.predator.client.render.block.FreeElementRotations;
import net.minecraft.client.renderer.block.model.BlockElementRotation;
import net.minecraft.client.renderer.block.model.FaceBakery;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nov 20 - bakes the any-angle turn of a {@link FreeElementRotations} element into its quads. Vanilla's
 * {@code applyElementRotation} is called once per vertex, before the blockstate's own rotation, so turning the vertex
 * here lands it exactly where vanilla's single-axis turn would have.
 */
@Mixin(FaceBakery.class)
public abstract class MixinFaceBakery_FreeRotation {

    @Inject(method = "applyElementRotation", at = @At("HEAD"), cancellable = true)
    private void avp_predator$freeRotation(Vector3f vertex, @Nullable BlockElementRotation rotation, CallbackInfo ci) {
        if (rotation != null && FreeElementRotations.apply(vertex, rotation)) {
            ci.cancel();
        }
    }
}
