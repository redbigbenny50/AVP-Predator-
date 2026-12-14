package com.predator.client.animation.entity;

import com.blib.api.client.animation.v1.animator.AzAnimationContext;
import com.blib.api.client.animation.v1.animator.AzAnimatorConfig;
import com.blib.api.client.animation.v1.animator.AzEntityAnimator;
import com.blib.api.client.animation.v1.pose.AzPoseModifierRegistry;
import com.blib.api.client.animation.v1.track.AzAnimationTrack;
import com.blib.api.client.animation.v1.track.AzAnimationTrackContainer;
import com.predator.PredatorResources;
import com.predator.client.animation.BasicAnimationUtils;
import com.predator.common.gameplay.entity.living.yautja.Yautja;
import com.predator.common.gameplay.entity.living.yautja.YautjaAnimationRefs;
import com.predator.common.gameplay.entity.living.yautja.caster.PlasmaCaster;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class YautjaAnimator extends AzEntityAnimator<Yautja> {

    /**
     * Must match the asset filename, {@code yautja_jungle.animation.json}: a missing animation file makes
     * {@code AzAnimator.getAnimation} throw an NPE on the render thread the first time a yautja ticks.
     */
    private static final String NAME = "yautja_jungle";

    private static final ResourceLocation ANIMATION = PredatorResources.entityAnimationLocation(NAME);

    /**
     * Mid-body, in geo units above the feet. The model stands about 40 units tall (the hip pivot is at 15 and the head
     * at ~32), so 20 puts the swim rotation through the middle of the torso.
     */
    private static final float BODY_CENTRE_HEIGHT = 20.0F;

    /**
     * Whether the dreadlocks were built with the caster collider, or null before they are built. The caster comes and
     * goes without a new model (shackling takes it, promotion past Youngblood gives it), so it is watched each frame.
     */
    private Boolean dreadlocksHaveCaster;

    private com.predator.common.gameplay.entity.living.yautja.YautjaBody dreadlockBody =
        com.predator.common.gameplay.entity.living.yautja.YautjaBody.JUNGLE;

    public YautjaAnimator() {
        super(AzAnimatorConfig.defaultConfig());
    }

    @Override
    public void registerTracks(AzAnimationTrackContainer<Yautja> animationTrackContainer) {
        animationTrackContainer.add(
            AzAnimationTrack.builder(this, YautjaAnimationRefs.FULL_BODY_CONTROLLER_NAME)
                .setTransitionLength(5)
                .build()
        );

        // The caster's own track; it shares no bone with the body track, so the caster fires independently of the
        // body clips. Short transition so the arm snaps up.
        animationTrackContainer.add(
            AzAnimationTrack.builder(this, YautjaAnimationRefs.CASTER_CONTROLLER_NAME)
                .setTransitionLength(3)
                .build()
        );

        // The attack track. Short transition so a swing snaps in and hands the arms straight back to the walk.
        animationTrackContainer.add(
            AzAnimationTrack.builder(this, YautjaAnimationRefs.ATTACK_CONTROLLER_NAME)
                .setTransitionLength(2)
                .build()
        );
    }

    @Override
    public @NotNull ResourceLocation getAnimationLocation(Yautja animatable) {
        return ANIMATION;
    }

    /** Spring physics on all 42 dreadlocks; see {@link YautjaDreadlockPhysics}. */
    @Override
    protected void registerPoseModifiers(AzPoseModifierRegistry<Yautja> modifiers) {
        // Chain length follows the body (Elder, Brute Leader and Ancient have longer dreadlocks), and with no caster
        // the dreadlocks must not bend around a hidden one. The body is read once (a new body is a new model and a new
        // animator); a caster change rebuilds the chains in updateDreadlockCaster.
        var poseContext = context();
        var yautja = poseContext != null ? poseContext.animatable() : null;
        var body = yautja != null ? yautja.getBody() : com.predator.common.gameplay.entity.living.yautja.YautjaBody.JUNGLE;
        var carriesCaster = yautja == null || yautja.carriesCaster();

        YautjaDreadlockPhysics.register(modifiers, body, carriesCaster);
        dreadlockBody = body;
        dreadlocksHaveCaster = carriesCaster;
    }

    /** Rebuilds the dreadlock chains when the caster appears or goes away, so they collide with what is drawn. */
    private void updateDreadlockCaster(Yautja animatable) {
        if (dreadlocksHaveCaster == null || dreadlocksHaveCaster == animatable.carriesCaster()) {
            return;
        }

        var modifiers = getPoseModifiers();

        for (int i = 0; modifiers.remove(YautjaDreadlockPhysics.ID_PREFIX + i); i++) {
            // Chains are numbered from 0 with no gaps; stop at the first missing one.
        }

        dreadlocksHaveCaster = animatable.carriesCaster();
        YautjaDreadlockPhysics.register(modifiers, dreadlockBody, dreadlocksHaveCaster);
    }

    @Override
    public void setCustomAnimations(Yautja animatable, float partialTick) {
        showHelmet(animatable, context());
        showWristBlades(animatable, context());
        showShoulderCaster(animatable, context());
        updateDreadlockCaster(animatable);
        applySwimPitch(animatable, context());
        applyCasterAim(animatable, context());
        applyHangTilt(animatable, context());

        // No procedural limb swing here: idle, walk and run animate the arm and leg bones, and setRotX overwrites
        // rather
        // than adds, so it would flatten every locomotion clip. The head look-at targets gNeckUpper, which no clip
        // animates.
        BasicAnimationUtils.applyHeadRotations(animatable, context(), partialTick, "gNeckUpper", 0F);
    }

    /**
     * Pitches the whole rig toward the swim direction. The {@code swim} clip is a surface stroke, so on its own a
     * diving yautja stays head-up. The pivot moves to mid-body ({@link #BODY_CENTRE_HEIGHT}) so the model stays on its
     * hitbox, and is reset to zero out of water. The root position is left to the clip's vertical bob.
     */
    private static void applySwimPitch(Yautja entity, AzAnimationContext<?> context) {
        var root = context.boneCache().getBakedModel().getBoneOrNull("root");

        if (root == null) {
            return;
        }

        var pitch = entity.getClientSwimPitch();

        if (Math.abs(pitch) < 0.05F) {
            root.setPivotY(0.0F);
            root.setRotX(0.0F);
            return;
        }

        root.setPivotY(BODY_CENTRE_HEIGHT);

        // Same sign convention as the head look-at in BasicAnimationUtils: nose-down is a NEGATIVE setRotX.
        root.setRotX(-pitch * Mth.DEG_TO_RAD);
    }

    /**
     * How far the body leans back under a lip. Partial on purpose: fully horizontal would put the yautja inside the
     * block it hangs from.
     */
    private static final float HANG_TILT_DEGREES = -35.0F;

    private static final float CASTER_MOUNT_BASE_YAW_RADIANS = (float) Math.toRadians(60.0);

    private static void applyCasterAim(Yautja entity, AzAnimationContext<?> context) {
        if (!entity.isCasterDeployed()) {
            return;
        }

        var mount = context.boneCache().getBakedModel().getBoneOrNull("gCasterMount");

        if (mount == null) {
            return;
        }

        var deltaYaw = Mth.clamp(
            Mth.wrapDegrees(entity.getCasterAimYaw() - entity.yBodyRot),
            -PlasmaCaster.AIM_YAW_LIMIT,
            PlasmaCaster.AIM_YAW_LIMIT
        );

        var pitch = Mth.clamp(
            entity.getCasterAimPitch(),
            -PlasmaCaster.AIM_PITCH_LIMIT,
            PlasmaCaster.AIM_PITCH_LIMIT
        );

        // Absolute, not additive: Az folds a bone's current rotation back into its snapshot, so adding to getRotY()
        // compounds every frame and spins the caster. Writing absolutely replaces the clip's deploy yaw, so add it
        // back:
        // caster.ready holds gCasterMount at -60 in bedrock, and the deserializer negates Y, so the bone carries +60.
        mount.setRotY(CASTER_MOUNT_BASE_YAW_RADIANS - deltaYaw * Mth.DEG_TO_RAD);

        // No base for pitch: every caster clip holds gCasterMount at x = 0.
        mount.setRotX(-pitch * Mth.DEG_TO_RAD);
    }

    /**
     * Hides the shoulder caster on a yautja that carries none ({@link Yautja#carriesCaster}). Set every frame, both
     * ways: a tier can change (the hunt promotes one), so a hidden caster must come back.
     */
    private static void showShoulderCaster(Yautja entity, AzAnimationContext<?> context) {
        var mount = context.boneCache().getBakedModel().getBoneOrNull("gCasterMount");

        if (mount != null) {
            mount.setHidden(!entity.carriesCaster());
        }
    }

    private static void showWristBlades(Yautja entity, AzAnimationContext<?> context) {
        var bakedModel = context.boneCache().getBakedModel();
        var blade = bakedModel.getBoneOrNull("gWristBlade");

        if (blade != null) {
            blade.setHidden(!entity.getMainHandItem().isEmpty() && !entity.isAggressive());
        }
    }

    /**
     * Tilts the body back when hanging under a one-block lip, so the head drops clear of the block. The hitbox half is
     * {@code Yautja.getDefaultDimensions} (1.5 tall while hanging); both read the same synced flag. Written every frame
     * while hanging: a bone the animator stops writing lerps back toward its bind pose. If it tips forward into the
     * wall instead of back under the lip, negate {@link #HANG_TILT_DEGREES}.
     */
    private static void applyHangTilt(Yautja entity, AzAnimationContext<?> context) {
        if (!entity.isClimbHanging()) {
            return;
        }

        var root = context.boneCache().getBakedModel().getBoneOrNull("root");

        if (root != null) {
            root.setRotX(HANG_TILT_DEGREES * Mth.DEG_TO_RAD);
        }
    }

    private static void showHelmet(Yautja entity, AzAnimationContext<?> context) {
        var bakedModel = context.boneCache().getBakedModel();
        var helmet = bakedModel.getBoneOrNull("gArmorMask");

        if (helmet != null) {
            helmet.setHidden(!entity.hasMask());
        }
    }
}
