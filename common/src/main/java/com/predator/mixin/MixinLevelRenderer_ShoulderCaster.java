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
 * Nov 18 - the shoulder caster in the world pass.
 * <ul>
 * <li>Start: the frame's camera is kept, for the reticle to project the target with (ShoulderCasterReticle), and the
 * muzzles of the last frame are let go (ShoulderCasterState).</li>
 * <li>After the entities: the laser sights, from the muzzles the entities just drew (ShoulderCasterLasers) - unless a
 * vision mode is running, when they are drawn over it instead (MixinGameRenderer_ShoulderCasterLasers).</li>
 * <li>End: anything drawn after this - the inventory screen's player - is not in the world.</li>
 * </ul>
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
