package com.predator.client.vision;

import com.blib.api.client.mod.v1.BLibClientMod;
import com.blib.api.client.shader.v1.BLibDistantHorizonsDepth;
import com.blib.api.client.shader.v1.BLibPostEffectInput;
import com.blib.api.client.shader.v1.BLibPostEffectSpec;
import com.blib.api.client.shader.v1.BLibPostEffectUniform;
import com.predator.Predator;
import com.predator.client.compatibility.PredatorClientCompatibility;
import com.predator.common.gameplay.component.PredatorVisionMode;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FogType;

/**
 * The vision post-effect. One shader handles every non-regular mode through a mode-id uniform, and runs while a
 * non-regular mode is active or a {@link PredatorVisionTransition} is in flight (so the wipe back to REGULAR shows).
 * {@code oldMode} and {@code newMode} are shader indices ({@link PredatorVisionMode#shaderIndex()}, not ordinals: night
 * is ordinal 1 but index 3); when equal, the shader skips the wipe.
 */
public final class PredatorVisionPostEffects {

    /**
     * How far a block heat source reaches, in blocks. Keep it well inside the scanner's radius ({@code
     * PredatorHeatSourceScanner.RADIUS_HORIZONTAL} / {@code RADIUS_VERTICAL}) so sources fade in rather than pop.
     * Sources combine by max, so a lava lake glows across the union of all their radii.
     */
    private static final float HEAT_SOURCE_RANGE = 6.0F;

    private PredatorVisionPostEffects() {
        throw new UnsupportedOperationException();
    }

    public static void register(BLibClientMod mod) {
        mod.postEffects()
            .register(
                BLibPostEffectSpec.builder(
                    Predator.MOD.resources().createLocation("vision"),
                    Predator.MOD.resources().createLocation("blib_post/vision")
                )
                    .withInput(BLibPostEffectInput.COLOR_TEXTURE)
                    .withInput(BLibPostEffectInput.ENTITY_MASK)
                    .withInput(BLibPostEffectInput.ENTITY_LIGHTMAP)
                    .withInput(BLibPostEffectInput.ENTITY_DRAW_DATA)
                    .withInput(BLibPostEffectInput.ENTITY_SPECULAR)
                    .withInput(BLibPostEffectInput.ENTITY_MATERIAL_ID)
                    .withInput(BLibPostEffectInput.DEPTH_TEXTURE)
                    // Distant Horizons' LODs leave Minecraft's depth at the far plane, so without DH's own depth they
                    // read
                    // as sky. The shader colours them as cold terrain (no heat sources or mobs out there).
                    .withInput(BLibPostEffectInput.DISTANT_HORIZONS_DEPTH)
                    .withUniform(new BLibPostEffectUniform.Int1("dhDepthActive", () -> BLibDistantHorizonsDepth.textureId() > 0 ? 1 : 0))
                    .withUniform(new BLibPostEffectUniform.Float1("dhFarDepth", BLibDistantHorizonsDepth::farDepth))
                    .withUniform(new BLibPostEffectUniform.Float1("wipeLineX", PredatorVisionPostEffects::wipeLineX))
                    .withUniform(new BLibPostEffectUniform.Int1("oldMode", PredatorVisionPostEffects::oldMode))
                    .withUniform(new BLibPostEffectUniform.Int1("newMode", PredatorVisionPostEffects::newMode))
                    .withUniform(
                        new BLibPostEffectUniform.Float4Array(
                            "heatSources",
                            PredatorHeatSourceScanner::packedSources,
                            // Counted in vec4s, and each heat box takes two.
                            PredatorHeatSourceScanner.MAX_SOURCES * 2
                        )
                    )
                    .withUniform(new BLibPostEffectUniform.Int1("heatSourceCount", PredatorHeatSourceScanner::sourceCount))
                    .withUniform(new BLibPostEffectUniform.Float1("heatSourceRange", () -> HEAT_SOURCE_RANGE))
                    .withUniform(new BLibPostEffectUniform.Int1("heatDebugView", PredatorVisionPostEffects::heatDebugView))
                    .withUniform(new BLibPostEffectUniform.Int1("cameraSubmerged", PredatorVisionPostEffects::cameraSubmerged))
                    .withUniform(new BLibPostEffectUniform.Float1("rainLevel", PredatorVisionPostEffects::rainLevel))
                    .enabledWhen(PredatorVisionPostEffects::shouldRun)
                    // Night vision only recolours the scene, so under a shader pack it skips BLib's entity redraw.
                    .needsEntitiesWhen(PredatorVisionClassification::isClassifying)
                    .priority(100)
                    .build()
            );
    }

    /** Shares the scanner's debug flag: one switch turns on both the log and the on-screen diagnostic. */
    private static int heatDebugView() {
        return "true".equalsIgnoreCase(System.getProperty("avp_predator.heatDebug")) ? 1 : 0;
    }

    /**
     * 1 while the view is underwater, so the sky path goes cold. Two checks OR-ed: the per-frame camera fluid and the
     * per-tick {@code isEyeInFluid} that vanilla uses for its overlay. They can disagree for a tick when entering
     * water, which showed as a flash of hot sky; OR-ing biases toward cold. The eye check only applies in first person,
     * non-spectator.
     */
    private static int cameraSubmerged() {
        var minecraft = Minecraft.getInstance();
        var camera = minecraft.gameRenderer.getMainCamera();

        if (camera.getFluidInCamera() == FogType.WATER) {
            return 1;
        }

        var player = minecraft.player;

        // Null-check getCameraType() here too: this runs during the world's first frames, and a null dereference then
        // crashes in the driver with no crash report or hs_err log.
        var cameraType = minecraft.options.getCameraType();

        if (player == null || player.isSpectator() || cameraType == null || !cameraType.isFirstPerson()) {
            return 0;
        }

        return player.isEyeInFluid(FluidTags.WATER) ? 1 : 0;
    }

    /** 0 clear, 1 full downpour. Thunder counts as rain here - the sky is just as covered either way. */
    private static float rainLevel() {
        var level = Minecraft.getInstance().level;

        return level == null ? 0.0F : level.getRainLevel(1.0F);
    }

    /**
     * {@return whether the vision is colouring the view this frame} For things that must keep their own colour and so
     * draw after it (the shoulder caster's lasers).
     */
    public static boolean isRunning() {
        return shouldRun();
    }

    private static boolean shouldRun() {
        if (PredatorClientCompatibility.areVisionsDisabledBySodium()) {
            return false;
        }

        // Off unless the wearer looks through their own mask: not in third person, as a spectator, or on another
        // entity's camera.
        if (!PredatorVisionAccessor.isLookingThroughMask()) {
            return false;
        }

        return PredatorVisionAccessor.currentVisionMode().usesVisionShader()
            || PredatorVisionTransition.isActive();
    }

    private static float wipeLineX() {
        return PredatorVisionTransition.isActive() ? PredatorVisionTransition.progress() : 1.0F;
    }

    private static int oldMode() {
        if (PredatorVisionTransition.isActive()) {
            return PredatorVisionTransition.oldMode().shaderIndex();
        }

        return PredatorVisionAccessor.currentVisionMode().shaderIndex();
    }

    private static int newMode() {
        if (PredatorVisionTransition.isActive()) {
            return PredatorVisionTransition.newMode().shaderIndex();
        }

        return PredatorVisionAccessor.currentVisionMode().shaderIndex();
    }
}
