package com.predator.common.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.predator.common.gameplay.clan.ClanReputation;
import com.predator.common.gameplay.clan.YautjaClan;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

/**
 * Nov 29 - {@code /avp_predator rep}: your rank and reputation with each clan; and, for ops, {@code /avp_predator debug
 * rep <player> <clan> set|add <amount>} to test the ranks.
 */
public final class PredatorRepCommand {

    private PredatorRepCommand() {}

    public static LiteralArgumentBuilder<CommandSourceStack> create() {
        return Commands.literal("rep").executes(PredatorRepCommand::showOwn);
    }

    public static LiteralArgumentBuilder<CommandSourceStack> createDebug() {
        return Commands.literal("rep")
            .then(
                Commands.argument("player", EntityArgument.player())
                    .then(
                        Commands.argument("clan", StringArgumentType.word())
                            .suggests(
                                (context, builder) -> SharedSuggestionProvider.suggest(
                                    Arrays.stream(YautjaClan.values()).map(YautjaClan::id),
                                    builder
                                )
                            )
                            .then(
                                Commands.literal("set")
                                    .then(
                                        Commands.argument("amount", IntegerArgumentType.integer())
                                            .executes(context -> change(context, true))
                                    )
                            )
                            .then(
                                Commands.literal("add")
                                    .then(
                                        Commands.argument("amount", IntegerArgumentType.integer())
                                            .executes(context -> change(context, false))
                                    )
                            )
                    )
            );
    }

    private static int showOwn(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var player = context.getSource().getPlayerOrException();
        show(context, player);
        return ClanReputation.points(player, YautjaClan.JUNGLE);
    }

    private static void show(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        for (var clan : YautjaClan.values()) {
            var points = ClanReputation.points(player, clan);
            var rank = ClanReputation.rank(player, clan);
            context.getSource()
                .sendSuccess(() -> Component.literal(clan.displayName() + ": " + rank.displayName() + " (" + points + ")"), false);
        }
    }

    private static int change(CommandContext<CommandSourceStack> context, boolean set) throws CommandSyntaxException {
        var player = EntityArgument.getPlayer(context, "player");
        var clan = YautjaClan.byId(StringArgumentType.getString(context, "clan"));

        if (clan == null) {
            context.getSource().sendFailure(Component.literal("Unknown clan. Clans: jungle, lost, warlord, ronin, midnight, primal"));
            return 0;
        }

        var amount = IntegerArgumentType.getInteger(context, "amount");

        if (set) {
            ClanReputation.set(player, clan, amount);
        } else {
            ClanReputation.change(player, clan, amount, "command");
        }

        show(context, player);
        return 1;
    }
}
