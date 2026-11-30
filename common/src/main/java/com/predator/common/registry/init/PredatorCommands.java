package com.predator.common.registry.init;

import com.blib.api.common.registry.v1.impl.BLibCommandRegistry;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.predator.Predator;
import com.predator.common.command.PredatorPathDebugCommand;
import com.predator.common.command.PredatorVisionTransitionDurationCommand;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public class PredatorCommands {

    private static final BLibCommandRegistry REGISTRY = Predator.MOD.registries().createCommandRegistry();

    public static void initialize() {
        REGISTRY.register(
            LiteralArgumentBuilder.<CommandSourceStack>literal(Predator.MOD.id())
                .then(com.predator.common.command.PredatorHonorCommand.create())
                // Nov 29 - your rank and reputation with each clan.
                .then(com.predator.common.command.PredatorRepCommand.create())
                // Nov 29 - ops: reputation, challenges and a one-command demo setup (see PredatorFactionCommand).
                .then(com.predator.common.command.PredatorFactionCommand.create())
                // Oct 16: admin control over the hunts - ops only, not a debug tool.
                .then(
                    Commands.literal("hunt")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(com.predator.common.command.PredatorHuntExemptCommand.create())
                )
                .then(
                    Commands.literal("debug")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(PredatorVisionTransitionDurationCommand.create())
                        .then(PredatorPathDebugCommand.create())
                        .then(PredatorPathDebugCommand.createCaster())
                        .then(PredatorPathDebugCommand.createCloak())
                        .then(PredatorPathDebugCommand.createHunter())
                        .then(PredatorPathDebugCommand.createTier())
                        .then(com.predator.common.command.PredatorCorpseDebugCommand.create())
                        .then(com.predator.common.command.PredatorHonorCommand.createDebug())
                        .then(com.predator.common.command.PredatorRepCommand.createDebug())
                        .then(com.predator.common.command.PredatorHuntCommand.createDebug())
                )
        );

        // Nov 8 - /avp arena storage: its own root with no permission, so it works with cheats off.
        REGISTRY.register(com.predator.common.gameplay.arena.ArenaStorageCommand.create());
    }
}
