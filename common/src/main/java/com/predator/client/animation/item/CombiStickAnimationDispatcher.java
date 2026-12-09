package com.predator.client.animation.item;

import com.blib.api.client.animation.v1.command.AzCommand;
import com.blib.api.client.animation.v1.command.AzTarget;
import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehaviors;
import com.predator.common.gameplay.item.combistick.CombiStickItem;
import com.predator.common.gameplay.item.combistick.CombiStickState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Plays the combi stick's open, loop and close clips on the item model. The yautja's body clips are separate; both stay
 * in step by reading the same state on the stack, so this works for players too.
 * <p>
 * Dispatches only on a state change (remembered per stack, weak keys), otherwise {@code combi.open} would restart every
 * frame and never visibly extend.
 */
public final class CombiStickAnimationDispatcher {

    private static final Map<ItemStack, CombiStickState> LAST_PLAYED = new WeakHashMap<>();

    /**
     * Holds the stick shut. The geo's bind pose is extended, so without a held pose the stick flashes fully open when
     * first equipped.
     */
    private static final AzCommand<ItemStack> SHUT = AzCommand.<ItemStack>idempotent()
        .play(AzTarget.track(CombiStickAnimator.TRACK), "combi.shut", AzPlayBehaviors.HOLD_ON_LAST_FRAME)
        .build();

    private static final AzCommand<ItemStack> OPEN = AzCommand.<ItemStack>replay()
        .play(AzTarget.track(CombiStickAnimator.TRACK), "combi.open", AzPlayBehaviors.PLAY_ONCE)
        .build();

    /** Idempotent so the loop does not restart every tick and jitter in the hand. */
    private static final AzCommand<ItemStack> LOOP = AzCommand.<ItemStack>idempotent()
        .play(AzTarget.track(CombiStickAnimator.TRACK), "combi.loop", AzPlayBehaviors.LOOP)
        .build();

    private static final AzCommand<ItemStack> CLOSE = AzCommand.<ItemStack>replay()
        .play(AzTarget.track(CombiStickAnimator.TRACK), "combi.close", AzPlayBehaviors.PLAY_ONCE)
        .build();

    private CombiStickAnimationDispatcher() {
        throw new UnsupportedOperationException();
    }

    /**
     * Called from the renderer each frame; dispatches only when the state has changed. Needs the holder because BLib
     * keys item animators by the carrying entity; a null holder animates nothing.
     */
    public static void update(Entity holder, ItemStack stack) {
        if (holder == null || !(stack.getItem() instanceof CombiStickItem)) {
            return;
        }

        var state = CombiStickItem.stateOf(stack);
        var last = LAST_PLAYED.get(stack);

        if (state == last) {
            return;
        }

        LAST_PLAYED.put(stack, state);

        switch (state) {
            case OPENING -> OPEN.dispatchForItem(holder, stack);
            case EXTENDED -> LOOP.dispatchForItem(holder, stack);
            case CLOSING -> CLOSE.dispatchForItem(holder, stack);

            // Hold combi.shut: the bind pose is extended, not closed.
            case COLLAPSED -> SHUT.dispatchForItem(holder, stack);
        }
    }
}
