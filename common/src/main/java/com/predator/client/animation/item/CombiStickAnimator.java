package com.predator.client.animation.item;

import com.blib.api.client.animation.v1.animator.AzAnimatorConfig;
import com.blib.api.client.animation.v1.animator.AzItemAnimator;
import com.blib.api.client.animation.v1.track.AzAnimationTrack;
import com.blib.api.client.animation.v1.track.AzAnimationTrackContainer;
import com.predator.PredatorResources;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Drives the combi stick's telescoping clips: {@code combi.open} (0.25 s, held), {@code combi.loop} and
 * {@code combi.close} (0.17 s, held). One track: the whole item is a single mechanism.
 */
/* Must extend AzItemAnimator, not AzAnimator: BLib's ItemStack.setAnimator casts to it. */
public class CombiStickAnimator extends AzItemAnimator {

    public static final String NAME = "combi_stick";

    public static final String TRACK = "combi";

    private static final ResourceLocation ANIMATION = PredatorResources.itemAnimationLocation(NAME);

    public CombiStickAnimator() {
        super(AzAnimatorConfig.defaultConfig());
    }

    @Override
    public void registerTracks(@NotNull AzAnimationTrackContainer<ItemStack> container) {
        container.add(
            AzAnimationTrack.builder(this, TRACK)
                // No transition: open and close are only a few ticks long, and a blend would make the segments fade,
                // not slide.
                .setTransitionLength(0)
                .build()
        );
    }

    /**
     * Drives the open/close clips from the stack's state. Called every frame; the dispatcher only plays a clip when the
     * state changes. Needs COMBI_STICK registered in AzIdentityRegistry, or the animator is rebuilt every frame.
     */
    @Override
    public void setCustomAnimations(ItemStack stack, float partialTicks) {
        super.setCustomAnimations(stack, partialTicks);

        CombiStickAnimationDispatcher.update(net.minecraft.client.Minecraft.getInstance().player, stack);
    }

    @Override
    public @NotNull ResourceLocation getAnimationLocation(@NotNull ItemStack stack) {
        return ANIMATION;
    }
}
