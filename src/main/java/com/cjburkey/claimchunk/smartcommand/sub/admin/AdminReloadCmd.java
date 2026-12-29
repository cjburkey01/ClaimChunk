package com.cjburkey.claimchunk.smartcommand.sub.admin;

import claimchunk.dependency.de.goldmensch.commanddispatcher.Executor;

import com.cjburkey.claimchunk.CCLog;
import com.cjburkey.claimchunk.ClaimChunk;
import com.cjburkey.claimchunk.smartcommand.CCSubCommand;

import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class AdminReloadCmd extends CCSubCommand {

    public AdminReloadCmd(ClaimChunk claimChunk) {
        super(claimChunk, Executor.CONSOLE_PLAYER, false, "admin");
    }

    @Override
    public @Nullable String getDescription() {
        return claimChunk.getMessages().cmdReload;
    }

    @Override
    public CCArg[] getPermittedArguments() {
        return new CCArg[0];
    }

    @Override
    public int getRequiredArguments() {
        return 0;
    }

    @Override
    public boolean onCall(@NotNull String cmdUsed, @NotNull CommandSender executor, String[] args) {
        // Simulate a restart
        claimChunk.onDisable();
        claimChunk.onLoad();
        claimChunk.onEnable();
        CCLog.info("Performing reload! See you on the other side!");
        messageChat(executor, claimChunk.getMessages().reloadComplete);
        return true;
    }
}
