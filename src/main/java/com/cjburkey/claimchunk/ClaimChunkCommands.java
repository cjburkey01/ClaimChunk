package com.cjburkey.claimchunk;

import com.cjburkey.claimchunk.chunk.ChunkPos;
import com.cjburkey.claimchunk.event.events.PlayerAttemptClaimEvent;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.tree.LiteralCommandNode;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Responsible for creating the new {@code /chunk} command and registering execution handlers.
 *
 * @since 0.2.0
 */
class ClaimChunkCommands {

    private static final DynamicCommandExceptionType ERROR_IN_GAME_ONLY =
            new DynamicCommandExceptionType(cmd ->
                    new LiteralMessage(
                            String.format("/%s can only be executed by in-game players.", cmd)));

    static @NotNull LiteralCommandNode<CommandSourceStack> newClaimChunkRootCommand() {
        return Commands.literal("newchunk")
                .then(Commands.literal("claim").executes(ClaimChunkCommands::cmdClaim))
                .then(Commands.literal("unclaim").executes(ClaimChunkCommands::cmdUnclaim))
                .build();
    }

    private static int cmdClaim(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        // Make sure it's a player
        var executor = context.getSource().getExecutor();
        if (!(executor instanceof Player player)) {
            throw ERROR_IN_GAME_ONLY.create("chunk claim");
        }

        // Send out cancellable attempt claim event
        var chunk = player.getChunk();
        var attemptClaimEvent = new PlayerAttemptClaimEvent(player, player.getChunk());
        Bukkit.getPluginManager().callEvent(attemptClaimEvent);
        var chunkPos = new ChunkPos(chunk);
        if (attemptClaimEvent.isCancelled()) {
            CCLog.debug("Player {} denied from claiming chunk {}", player.getName(), chunkPos);
            return 0;
        }

        CCLog.debug("Player {} claiming chunk", player.getName(), chunkPos);
        player.sendMessage(Component.translatable("claim.success-this"));

        return Command.SINGLE_SUCCESS;
    }

    private static int cmdUnclaim(CommandContext<CommandSourceStack> context) {
        CCLog.debug("Command /chunk unclaim");
        return Command.SINGLE_SUCCESS;
    }
}
