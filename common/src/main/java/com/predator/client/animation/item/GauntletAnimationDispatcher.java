package com.predator.client.animation.item;

import com.blib.api.client.animation.v1.command.AzCommand;
import com.blib.api.client.animation.v1.command.AzTarget;
import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehaviors;
import com.predator.common.gameplay.item.GauntletItem;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Plays the gauntlet's clips, picking the left or right set from the arm wearing it. {@code ready} loops and is
 * idempotent; {@code open}, {@code close} and {@code fire} replay each time they happen.
 * <p>
 * Not called anywhere at present (kept for when the gauntlet's clips are wired); nothing here runs per frame.
 */
public final class GauntletAnimationDispatcher {

    private static final Map<ItemStack, String> LAST_PLAYED = new WeakHashMap<>();

    /**
     * Keeps a running one-shot from being overwritten: once wired, {@code ready} would be dispatched every frame and
     * would replace a fire, open or close clip on the next frame.
     */
    private static final Map<ItemStack, Long> HOLD_UNTIL = new WeakHashMap<>();

    private GauntletAnimationDispatcher() {
        throw new UnsupportedOperationException();
    }

    /** The looping resting pose. Meant to be called every frame once wired, so it must stay idempotent. */
    public static void ready(Player player, ItemStack stack) {
        if (!GauntletItem.isEquipped(player, stack)) {
            LAST_PLAYED.remove(stack);
            HOLD_UNTIL.remove(stack);

            return;
        }

        // Do not stomp a one-shot that is still running.
        var hold = HOLD_UNTIL.get(stack);

        if (hold != null && System.currentTimeMillis() < hold) {
            return;
        }

        play(player, stack, "ready", AzPlayBehaviors.LOOP, 0L);
    }

    /** 250 ms is the authored length of gauntlet.&lt;side&gt;.open. */
    public static void open(Player player, ItemStack stack) {
        // Held, not played once: the wrist door stays open until close, and a held clip keeps ready from replaying over
        // it while the GUI is up.
        play(player, stack, "open", AzPlayBehaviors.HOLD_ON_LAST_FRAME, Long.MAX_VALUE);
    }

    public static void close(Player player, ItemStack stack) {
        play(player, stack, "close", AzPlayBehaviors.PLAY_ONCE, 250L);
    }

    /** 333 ms, the authored length of gauntlet.&lt;side&gt;.fire. */
    public static void fire(Player player, ItemStack stack) {
        play(player, stack, "fire", AzPlayBehaviors.PLAY_ONCE, 333L);
    }

    /**
     * The side comes from {@code getMainArm()}: the gauntlet sits in the offhand, so a left-handed player wears it on
     * the right and needs the right-hand clips.
     */
    private static void play(
        Player player,
        ItemStack stack,
        String clip,
        com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehavior behavior,
        long holdMillis
    ) {
        var looping = behavior == AzPlayBehaviors.LOOP;
        var side = GauntletItem.arm(player) == HumanoidArm.LEFT ? "left" : "right";
        var name = "gauntlet." + side + "." + clip;

        if (looping) {
            if (name.equals(LAST_PLAYED.get(stack))) {
                return;
            }

            LAST_PLAYED.put(stack, name);
        } else {
            // Clearing this lets ready re-dispatch once the hold expires instead of freezing on the one-shot's last
            // frame.
            LAST_PLAYED.remove(stack);
            // Long.MAX_VALUE means "hold until something else plays"; adding it to the clock would overflow.
            HOLD_UNTIL.put(
                stack,
                holdMillis == Long.MAX_VALUE ? Long.MAX_VALUE : System.currentTimeMillis() + holdMillis
            );
        }

        var command = looping
            ? AzCommand.<ItemStack>idempotent()
                .play(AzTarget.track(GauntletAnimator.TRACK), name, AzPlayBehaviors.LOOP)
                .build()
            : AzCommand.<ItemStack>replay()
                .play(AzTarget.track(GauntletAnimator.TRACK), name, behavior)
                .build();

        command.dispatchForItem(player, stack);
    }
}
