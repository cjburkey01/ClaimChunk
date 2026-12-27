package com.cjburkey.claimchunk;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import org.jetbrains.annotations.NotNull;

/**
 * Responsible for creating the new {@code /chunk} command and registering execution handlers.
 *
 * @since 0.2.0
 */
class NewCommands {

    static @NotNull LiteralCommandNode<CommandSourceStack> newClaimChunkRootCommand() {
        return Commands.literal("newchunk")
                .then(Commands.literal("claim").executes(NewCommands::cmdClaim))
                .then(Commands.literal("unclaim").executes(NewCommands::cmdUnclaim))
                .build();
    }

    private static int cmdClaim(CommandContext<CommandSourceStack> context) {
        CCLog.debug("Command /chunk claim");
        return Command.SINGLE_SUCCESS;
    }

    private static int cmdUnclaim(CommandContext<CommandSourceStack> context) {
        CCLog.debug("Command /chunk unclaim");
        return Command.SINGLE_SUCCESS;
    }
}
