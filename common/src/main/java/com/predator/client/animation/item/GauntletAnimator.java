package com.predator.client.animation.item;

import com.blib.api.client.animation.v1.animator.AzAnimatorConfig;
import com.blib.api.client.animation.v1.animator.AzItemAnimator;
import com.blib.api.client.animation.v1.track.AzAnimationTrack;
import com.blib.api.client.animation.v1.track.AzAnimationTrackContainer;
import com.blib.api.client.model.v1.AzBone;
import com.predator.PredatorResources;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Drives the gauntlet's clips. Extends {@code AzItemAnimator}, not the raw {@code AzAnimator}, for the item Molang
 * setup. BLib only swaps an arm bone for the real player arm while a track is playing; otherwise the arm cubes draw as
 * plain geo, so the {@code ready} loop must be running (it is started server-side).
 */
public class GauntletAnimator extends AzItemAnimator {

    public static final String NAME = "gauntlet";

    public static final String TRACK = "gauntlet";

    private static final ResourceLocation ANIMATION = PredatorResources.itemAnimationLocation(NAME);

    public GauntletAnimator() {
        super(AzAnimatorConfig.defaultConfig());
    }

    @Override
    public void registerTracks(@NotNull AzAnimationTrackContainer<ItemStack> container) {
        container.add(
            AzAnimationTrack.builder(this, TRACK)
                // No blend: open and close are 0.25s and fire is 0.33s, so a transition would eat most of the motion.
                .setTransitionLength(0)
                .build()
        );
    }

    // No animation is started on the client: BLib hands out a new animator per frame for a held item, so the loop is
    // started server-side from GauntletItem.inventoryTick and synced.

    @Override
    public @NotNull ResourceLocation getAnimationLocation(@NotNull ItemStack stack) {
        return ANIMATION;
    }

    /**
     * Hides the arm that is not wearing the gauntlet by scaling its bone to zero ({@code AzItemArmRenderUtil} skips a
     * zero-scaled arm). Follows the clip playing: a {@code left} clip hides {@code rightArm} and vice versa. Runs after
     * the keyframes are applied, so nothing overwrites the scale before rendering.
     */
    @Override
    public void setCustomAnimations(ItemStack stack, float partialTicks) {
        var model = context().boneCache().getBakedModel();

        if (model == null) {
            return;
        }

        var side = currentSide();

        if (side == null) {
            return;
        }

        hide(model.getBoneOrNull(side.equals("left") ? "rightArm" : "leftArm"));
    }

    /** {@return "left" or "right" from the clip on the track, or null if nothing has played} */
    private String currentSide() {
        var track = getAnimationTrackContainer().getOrNull(TRACK);

        if (track == null || track.currentAnimation() == null) {
            return null;
        }

        var name = track.currentAnimation().animation().name();

        if (name.contains(".left.")) {
            return "left";
        }

        return name.contains(".right.") ? "right" : null;
    }

    private static void hide(AzBone bone) {
        if (bone != null) {
            bone.setScaleX(0.0F);
            bone.setScaleY(0.0F);
            bone.setScaleZ(0.0F);
        }
    }
}
