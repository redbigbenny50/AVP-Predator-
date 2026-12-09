package com.predator.common.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.predator.client.vision.PredatorVisionTransition;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * Debug command to read, set (in ms) or {@code reset} the vision-mode transition duration, under
 * {@code /avp_predator debug vision_transition_duration}. The duration is a client-side static, so it only takes effect
 * in singleplayer; on a dedicated server it changes nothing the client sees.
 */
public final class PredatorVisionTransitionDurationCommand {

    private static final long MIN_DURATION_MS = 1L;

    private static final long MAX_DURATION_MS = 10_000L;

    private PredatorVisionTransitionDurationCommand() {
        throw new UnsupportedOperationException();
    }

    public static LiteralArgumentBuilder<CommandSourceStack> create() {
        return Commands.literal("vision_transition_duration")
            .executes(PredatorVisionTransitionDurationCommand::print)
            .then(Commands.literal("reset").executes(PredatorVisionTransitionDurationCommand::reset))
            .then(
                Commands.argument("ms", LongArgumentType.longArg(MIN_DURATION_MS, MAX_DURATION_MS))
                    .executes(ctx -> set(ctx, LongArgumentType.getLong(ctx, "ms")))
            );
    }

    private static int print(CommandContext<CommandSourceStack> context) {
        var current = PredatorVisionTransition.durationMs();
        context.getSource()
            .sendSuccess(() -> Component.literal("Vision transition duration: " + current + " ms"), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int set(CommandContext<CommandSourceStack> context, long ms) {
        PredatorVisionTransition.setDurationMs(ms);
        context.getSource()
            .sendSuccess(() -> Component.literal("Vision transition duration set to " + ms + " ms"), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int reset(CommandContext<CommandSourceStack> context) {
        PredatorVisionTransition.setDurationMs(PredatorVisionTransition.DEFAULT_DURATION_MS);
        context.getSource()
            .sendSuccess(
                () -> Component.literal(
                    "Vision transition duration reset to " + PredatorVisionTransition.DEFAULT_DURATION_MS + " ms"
                ),
                false
            );
        return Command.SINGLE_SUCCESS;
    }
}
