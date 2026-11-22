package com.predator.client.render.entity.worshipper;

import com.blib.api.client.animation.v1.animator.AzAnimatorConfig;
import com.blib.api.client.animation.v1.animator.AzEntityAnimator;
import com.blib.api.client.animation.v1.track.AzAnimationTrack;
import com.blib.api.client.animation.v1.track.AzAnimationTrackContainer;
import com.predator.PredatorResources;
import com.predator.common.gameplay.entity.living.worshipper.WorshipperAnimationDispatcher;
import com.predator.common.gameplay.entity.living.worshipper.WorshipperEntity;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 8 - the worshipper clips: the body's loop on one track, the attacks over it on another. The head follows where
 * the worshipper looks; a masked worshipper's nose is hidden (it would poke through the mask).
 */
public class WorshipperAnimator extends AzEntityAnimator<WorshipperEntity> {

    private static final ResourceLocation ANIMATION = PredatorResources.location("animations/entity/worshipper.animation.json");

    public WorshipperAnimator() {
        super(AzAnimatorConfig.defaultConfig());
    }

    @Override
    public void registerTracks(AzAnimationTrackContainer<WorshipperEntity> container) {
        container.add(AzAnimationTrack.builder(this, WorshipperAnimationDispatcher.BASE_TRACK).setTransitionLength(4).build());
        container.add(AzAnimationTrack.builder(this, WorshipperAnimationDispatcher.ACTION_TRACK).setTransitionLength(2).build());
    }

    @Override
    public @NotNull ResourceLocation getAnimationLocation(WorshipperEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void setCustomAnimations(WorshipperEntity animatable, float partialTicks) {
        super.setCustomAnimations(animatable, partialTicks);

        // The head follows the look, the same call the colonists use.
        com.blib.api.client.animation.v1.BLibEntityAnimationUtils.applyHeadRotations(animatable, context(), partialTicks, "gHead", 0F);

        var model = context().boneCache().getBakedModel();
        var nose = model.getBoneOrNull("gNose");
        if (nose != null) {
            nose.setHidden(animatable.isMasked());
        }
    }
}
