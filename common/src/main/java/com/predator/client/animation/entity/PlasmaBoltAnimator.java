package com.predator.client.animation.entity;

import com.blib.api.client.animation.v1.animator.AzAnimatorConfig;
import com.blib.api.client.animation.v1.animator.AzEntityAnimator;
import com.blib.api.client.animation.v1.track.AzAnimationTrack;
import com.blib.api.client.animation.v1.track.AzAnimationTrackContainer;
import com.predator.PredatorResources;
import com.predator.common.gameplay.entity.projectile.PlasmaBoltAnimationDispatcher;
import com.predator.common.gameplay.entity.projectile.PlasmaBoltProjectile;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/**
 * Runs {@code bolt.fire}, which carries the model's 0.363 scale and the {@code gBolt} offset.
 * <p>
 * Zero transition length: a bolt lives well under a second, and a blend-in would show the model shrinking from full
 * size over the first frames of every shot.
 */
public class PlasmaBoltAnimator extends AzEntityAnimator<PlasmaBoltProjectile> {

    private static final String NAME = "plasma_bolt";

    private static final ResourceLocation ANIMATION = PredatorResources.entityAnimationLocation(NAME);

    /**
     * Mirrors {@code bolt.fire}; kept in step with the clip by hand, so update both if the model is rescaled. Written
     * every frame so it cannot drift back to the bind pose.
     */
    private static final float BOLT_SCALE = 0.363F;

    /** Mirrors the {@code gBolt} offset in {@code bolt.fire}, in model units. */
    private static final float BOLT_OFFSET_Y = -27.0F;

    public PlasmaBoltAnimator() {
        super(AzAnimatorConfig.defaultConfig());
    }

    @Override
    public void registerTracks(AzAnimationTrackContainer<PlasmaBoltProjectile> animationTrackContainer) {
        animationTrackContainer.add(
            AzAnimationTrack.builder(this, PlasmaBoltAnimationDispatcher.BOLT_CONTROLLER_NAME)
                .setTransitionLength(0)
                .build()
        );
    }

    @Override
    public @NotNull ResourceLocation getAnimationLocation(PlasmaBoltProjectile animatable) {
        return ANIMATION;
    }

    /**
     * Pitches the bolt to its flight angle and pins its scale and offset.
     * <p>
     * No heading yaw here: {@code AzEntityModelRenderer.applyRotations} already applies {@code getYRot()}, and adding
     * it again made the bolt fly sideways. The renderer never applies pitch to a non-living entity, so that is done
     * here.
     */
    @Override
    public void setCustomAnimations(PlasmaBoltProjectile animatable, float partialTick) {
        var root = context().boneCache().getBakedModel().getBoneOrNull("root");

        if (root == null) {
            return;
        }

        // Pitch from velocity, not getXRot(): the entity pitch is smoothed by lerpRotation and lags badly on
        // a projectile that lives under a second.
        var motion = animatable.getDeltaMovement();
        var horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);

        if (horizontal + Math.abs(motion.y) < 1.0E-4) {
            return;
        }

        // A constant half turn, not the heading: the model faces +Z after its bind rotation, while the
        // renderer's yaw assumes -Z, so without this it flies tail-first.
        root.setRotY(Mth.PI);

        // With gBolt's [180, 0, -135] bind rotation, Ry(180) * Rx(t) puts the nose at elevation sin(t), so
        // t = atan2(dy, horizontal) matches the flight direction exactly.
        root.setRotX((float) Mth.atan2(motion.y, horizontal));

        // Scale and offset are written every frame rather than left to bolt.fire: once that zero-length clip's
        // queue drains, AzCachedBoneUpdateUtil lerps the bones back to bind pose and the bolt inflates mid-flight.
        root.setScaleX(BOLT_SCALE);
        root.setScaleY(BOLT_SCALE);
        root.setScaleZ(BOLT_SCALE);

        var bolt = context().boneCache().getBakedModel().getBoneOrNull("gBolt");

        if (bolt != null) {
            bolt.setPosY(BOLT_OFFSET_Y);
        }
    }
}
