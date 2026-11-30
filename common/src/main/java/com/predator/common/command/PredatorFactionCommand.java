package com.predator.common.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.predator.common.gameplay.clan.ClanRank;
import com.predator.common.gameplay.clan.ClanReputation;
import com.predator.common.gameplay.clan.YautjaClan;
import com.predator.common.gameplay.hunt.HonorLedger;
import com.predator.common.gameplay.hunt.HuntChallenges;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Nov 29 - admin and single-player tools for the clan reputation and the faction hub: to fix a stuck player, or to show
 * the whole system off quickly (streams, testing). Ops only (cheats on in single player).
 * <ul>
 * <li>{@code /avp_predator faction show <player>} - every clan's rank and rep, honor, today's limits, hunt status.</li>
 * <li>{@code rep <player> <clan|all> set|add <amount>} - change rep (rank messages as usual).</li>
 * <li>{@code rank <player> <clan|all> <rank>} - jump straight to a rank (its starting rep).</li>
 * <li>{@code reset <player>} - every clan back to 0 (Prey) and today's limits cleared.</li>
 * <li>{@code limits <player> reset} - today's trophy sales, altar offerings, trade/defend/worthy rep caps and bounty
 * count start again.</li>
 * <li>{@code challenge <player> unlock|lock|waits|cancel|refund} - challenges open or shut, waits cleared, the current
 * challenge ended (refund gives the stake back).</li>
 * <li>{@code moonhunts <player> on|off} - the full-moon hunts, no unlock needed.</li>
 * <li>{@code demo <player>} - everything open at once for a showcase: Blood Kin with every clan, 10,000 honor,
 * challenges unlocked, no waits, today's limits cleared.</li>
 * </ul>
 * Every change sends the player fresh faction hub numbers, so an open hub shows it at once.
 */
public final class PredatorFactionCommand {

    private static final int DEMO_HONOR = 10000;

    private PredatorFactionCommand() {}

    public static LiteralArgumentBuilder<CommandSourceStack> create() {
        return Commands.literal("faction")
            .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("show").then(player().executes(PredatorFactionCommand::show)))
            .then(
                Commands.literal("rep")
                    .then(
                        player().then(
                            clan().then(Commands.literal("set").then(amount().executes(context -> rep(context, true))))
                                .then(Commands.literal("add").then(amount().executes(context -> rep(context, false))))
                        )
                    )
            )
            .then(
                Commands.literal("rank")
                    .then(
                        player().then(
                            clan().then(
                                Commands.argument("rank", StringArgumentType.word())
                                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(rankIds(), builder))
                                    .executes(PredatorFactionCommand::rank)
                            )
                        )
                    )
            )
            .then(Commands.literal("reset").then(player().executes(PredatorFactionCommand::reset)))
            .then(
                Commands.literal("limits")
                    .then(player().then(Commands.literal("reset").executes(PredatorFactionCommand::resetLimits)))
            )
            .then(
                Commands.literal("challenge")
                    .then(
                        player().then(Commands.literal("unlock").executes(context -> unlock(context, true)))
                            .then(Commands.literal("lock").executes(context -> unlock(context, false)))
                            .then(Commands.literal("waits").executes(PredatorFactionCommand::waits))
                            .then(Commands.literal("cancel").executes(context -> cancel(context, false)))
                            .then(Commands.literal("refund").executes(context -> cancel(context, true)))
                    )
            )
            .then(
                Commands.literal("moonhunts")
                    .then(
                        player().then(Commands.literal("on").executes(context -> moon(context, true)))
                            .then(Commands.literal("off").executes(context -> moon(context, false)))
                    )
            )
            .then(Commands.literal("demo").then(player().executes(PredatorFactionCommand::demo)));
    }

    // ------------------------------------------------------------------------------------------------ arguments

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, ?> player() {
        return Commands.argument("player", EntityArgument.player());
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> clan() {
        return Commands.argument("clan", StringArgumentType.word())
            .suggests(
                (context, builder) -> SharedSuggestionProvider.suggest(
                    java.util.stream.Stream.concat(
                        java.util.stream.Stream.of("all"),
                        Arrays.stream(YautjaClan.values()).map(YautjaClan::id)
                    ),
                    builder
                )
            );
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, Integer> amount() {
        return Commands.argument("amount", IntegerArgumentType.integer(-100000, 100000));
    }

    private static List<String> rankIds() {
        return Arrays.stream(ClanRank.values()).map(rank -> rank.name().toLowerCase(Locale.ROOT)).toList();
    }

    /** {@return the clans named: one, or every clan for "all"} Sends the failure and returns null for a bad name. */
    private static List<YautjaClan> clans(CommandContext<CommandSourceStack> context) {
        var name = StringArgumentType.getString(context, "clan");

        if (name.equalsIgnoreCase("all")) {
            return List.of(YautjaClan.values());
        }

        var clan = YautjaClan.byId(name);

        if (clan == null) {
            context.getSource()
                .sendFailure(
                    Component.literal(
                        "Unknown clan. Use all, or one of: " + String.join(
                            ", ",
                            Arrays.stream(YautjaClan.values()).map(YautjaClan::id).toList()
                        )
                    )
                );
            return null;
        }

        return List.of(clan);
    }

    // ------------------------------------------------------------------------------------------------ commands

    private static int show(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var player = EntityArgument.getPlayer(context, "player");
        var source = context.getSource();
        var honor = HonorLedger.get(player.server).entry(player.getUUID()).honor();
        source.sendSuccess(() -> Component.literal(player.getName().getString() + " - honor " + honor), false);

        for (var clan : YautjaClan.values()) {
            var points = ClanReputation.points(player, clan);
            var rank = ClanReputation.rank(player, clan);
            source.sendSuccess(() -> Component.literal("  " + clan.displayName() + ": " + rank.displayName() + " (" + points + ")"), false);
        }

        var today = ClanReputation.today(player);
        var limits = new ArrayList<String>();
        today.forEach((name, used) -> limits.add(name + " " + used));
        source.sendSuccess(() -> Component.literal("  Today: " + (limits.isEmpty() ? "nothing used" : String.join(", ", limits))), false);
        source.sendSuccess(() -> Component.literal("  Hunts: " + HuntChallenges.statusText(player)), false);
        return 1;
    }

    private static int rep(CommandContext<CommandSourceStack> context, boolean set) throws CommandSyntaxException {
        var player = EntityArgument.getPlayer(context, "player");
        var clans = clans(context);

        if (clans == null) {
            return 0;
        }

        var amount = IntegerArgumentType.getInteger(context, "amount");

        for (var clan : clans) {
            if (set) {
                ClanReputation.set(player, clan, amount);
            } else {
                ClanReputation.set(player, clan, ClanReputation.points(player, clan) + amount);
            }
        }

        return done(context, player, (set ? "Set" : "Changed") + " reputation for " + player.getName().getString() + ".");
    }

    private static int rank(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var player = EntityArgument.getPlayer(context, "player");
        var clans = clans(context);

        if (clans == null) {
            return 0;
        }

        var name = StringArgumentType.getString(context, "rank");
        ClanRank rank = null;

        for (var candidate : ClanRank.values()) {
            if (candidate.name().equalsIgnoreCase(name)) {
                rank = candidate;
            }
        }

        if (rank == null) {
            context.getSource().sendFailure(Component.literal("Unknown rank. Ranks: " + String.join(", ", rankIds())));
            return 0;
        }

        // War Enemy has no floor; one below Blood Feud puts the player in it.
        var points = rank == ClanRank.WAR_ENEMY ? ClanRank.BLOOD_FEUD.startsAt() - 1 : rank.startsAt();

        for (var clan : clans) {
            ClanReputation.set(player, clan, points);
        }

        var shown = rank.displayName();
        return done(context, player, player.getName().getString() + " is now " + shown + ".");
    }

    private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var player = EntityArgument.getPlayer(context, "player");
        ClanReputation.resetAll(player);
        return done(context, player, "Reset every clan's reputation for " + player.getName().getString() + " (Prey, 0).");
    }

    private static int resetLimits(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var player = EntityArgument.getPlayer(context, "player");
        ClanReputation.clearToday(player);
        com.predator.common.gameplay.workstation.bounty.Bounties.get(player.server).resetToday(player.getUUID());
        return done(context, player, "Today's limits start again for " + player.getName().getString() + ".");
    }

    private static int unlock(CommandContext<CommandSourceStack> context, boolean unlocked) throws CommandSyntaxException {
        var player = EntityArgument.getPlayer(context, "player");
        HuntChallenges.setUnlocked(player, unlocked);
        return done(context, player, "Challenges " + (unlocked ? "unlocked" : "locked") + " for " + player.getName().getString() + ".");
    }

    private static int waits(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var player = EntityArgument.getPlayer(context, "player");
        HuntChallenges.clearWaits(player);
        return done(context, player, "Challenge waits cleared for " + player.getName().getString() + ".");
    }

    private static int cancel(CommandContext<CommandSourceStack> context, boolean refund) throws CommandSyntaxException {
        var player = EntityArgument.getPlayer(context, "player");
        var stake = HuntChallenges.cancel(player, refund);

        if (stake < 0) {
            context.getSource().sendFailure(Component.literal(player.getName().getString() + " has no challenge under way."));
            return 0;
        }

        return done(
            context,
            player,
            "Ended the challenge for " + player.getName().getString() + (refund ? " and gave back " + stake + " honor." : ".")
        );
    }

    private static int moon(CommandContext<CommandSourceStack> context, boolean on) throws CommandSyntaxException {
        var player = EntityArgument.getPlayer(context, "player");
        HuntChallenges.setAuto(player, on);
        return done(context, player, "Full-moon hunts " + (on ? "on" : "off") + " for " + player.getName().getString() + ".");
    }

    private static int demo(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var player = EntityArgument.getPlayer(context, "player");

        for (var clan : YautjaClan.values()) {
            ClanReputation.set(player, clan, ClanRank.BLOOD_KIN.startsAt());
        }

        var honor = HonorLedger.get(player.server);
        honor.setHonor(
            player.getUUID(),
            Math.max(DEMO_HONOR, honor.entry(player.getUUID()).honor()),
            com.predator.common.config.YautjaHonorConfig.unlockThreshold()
        );
        HuntChallenges.setUnlocked(player, true);
        HuntChallenges.clearWaits(player);
        ClanReputation.clearToday(player);
        com.predator.common.gameplay.workstation.bounty.Bounties.get(player.server).resetToday(player.getUUID());
        return done(
            context,
            player,
            player.getName().getString() + " is set up for a demo: Blood Kin with every clan, " + DEMO_HONOR
                + "+ honor, challenges open, no waits or limits."
        );
    }

    /** Tells the op, and refreshes the player's faction hub numbers. */
    private static int done(CommandContext<CommandSourceStack> context, ServerPlayer player, String message) {
        context.getSource().sendSuccess(() -> Component.literal(message), true);
        com.predator.common.network.PredatorServerListener.handleClanHubRequestPayload(
            com.predator.common.network.packet.C2SClanHubRequestPayload.INSTANCE,
            player
        );
        return 1;
    }
}
