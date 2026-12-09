package com.predator.mixin.cloak;

import com.predator.client.cloak.PredatorSceneColor;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Takes the scene-colour copy after terrain and before entities, so the copy never contains the cloaked body (which
 * would smear). Anchored on the {@code "entities"} profiler constant in {@code renderLevel}, which survives Sodium.
 */
@Mixin(LevelRenderer.class)
public abstract class MixinLevelRenderer_SceneColorCapture {

    @Inject(method = "renderLevel", at = @At(value = "CONSTANT", args = "stringValue=entities"))
    private void predator$captureSceneColour(
        net.minecraft.client.DeltaTracker deltaTracker,
        boolean renderBlockOutline,
        net.minecraft.client.Camera camera,
        net.minecraft.client.renderer.GameRenderer gameRenderer,
        net.minecraft.client.renderer.LightTexture lightTexture,
        org.joml.Matrix4f frustumMatrix,
        org.joml.Matrix4f projectionMatrix,
        CallbackInfo callbackInfo
    ) {
        // The camera and both matrices let the copy be limited to the part of the screen a cloak covers.
        PredatorSceneColor.capture(camera, frustumMatrix, projectionMatrix);
    }

    /**
     * Closes the level-render window. Anything drawn after it (inventory previews, screen entities) must not refract:
     * they use GUI matrices, so screen-space sampling is meaningless.
     */
    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void predator$endLevelRender(CallbackInfo callbackInfo) {
        PredatorSceneColor.endLevelRender();
        com.predator.client.cloak.PredatorCloakSounds.tick();
    }
}
