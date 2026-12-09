package com.predator.mixin;

import com.predator.client.shouldercaster.CasterCameraMatrices;
import com.predator.client.shouldercaster.ShoulderCasterLasers;
import com.predator.client.shouldercaster.ShoulderCasterState;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The shoulder caster in the world pass: at the start the camera is captured for the reticle and last frame's muzzles
 * are dropped; after the entities the laser sights are drawn (or over a vision mode, by
 * MixinGameRenderer_ShoulderCasterLasers); at the end, anything drawn later (the inventory's player) is not in the
 * world.
 */
@Mixin(LevelRenderer.class)
public abstract class MixinLevelRenderer_ShoulderCaster {

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void avp_predator$shoulderCasterBegin(
        DeltaTracker deltaTracker,
        boolean renderBlockOutline,
        Camera camera,
        GameRenderer gameRenderer,
        LightTexture lightTexture,
        Matrix4f frustumMatrix,
        Matrix4f projectionMatrix,
        CallbackInfo ci
    ) {
        CasterCameraMatrices.capture(camera.getPosition(), frustumMatrix, projectionMatrix);
        ShoulderCasterState.beginFrame();
    }

    @Inject(
        method = "renderLevel",
        at = @At(
            value = "INVOKE_STRING",
            target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
            args = "ldc=blockentities"
        )
    )
    private void avp_predator$shoulderCasterLasers(
        DeltaTracker deltaTracker,
        boolean renderBlockOutline,
        Camera camera,
        GameRenderer gameRenderer,
        LightTexture lightTexture,
        Matrix4f frustumMatrix,
        Matrix4f projectionMatrix,
        CallbackInfo ci
    ) {
        ShoulderCasterLasers.renderInWorld(deltaTracker.getGameTimeDeltaPartialTick(false));
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void avp_predator$shoulderCasterEnd(CallbackInfo ci) {
        ShoulderCasterState.endFrame();
    }
}
