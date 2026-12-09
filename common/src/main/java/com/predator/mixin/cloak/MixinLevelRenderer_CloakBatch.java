package com.predator.mixin.cloak;

import com.predator.client.cloak.PredatorCloakRendering;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Brackets the level's entity pass so cloaked entities' replay lanes can be drawn together instead of per entity. See
 * the cross-entity batching note in {@link PredatorCloakRendering}.
 * <p>
 * The flush is anchored on the {@code "blockentities"} profiler section, right after the entity loop and stable across
 * loaders. If it stops matching, {@code endLevelFrame} falls back to per-entity replay and logs once.
 */
@Mixin(LevelRenderer.class)
public abstract class MixinLevelRenderer_CloakBatch {

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void predator$beginCloakBatch(CallbackInfo callbackInfo) {
        PredatorCloakRendering.beginLevelFrame();
    }

    @Inject(
        method = "renderLevel",
        at = @At(
            value = "INVOKE_STRING",
            target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
            args = "ldc=blockentities"
        )
    )
    private void predator$flushCloakBatch(CallbackInfo callbackInfo) {
        PredatorCloakRendering.flushDeferredReplays();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void predator$endCloakBatch(CallbackInfo callbackInfo) {
        PredatorCloakRendering.endLevelFrame();
    }
}
