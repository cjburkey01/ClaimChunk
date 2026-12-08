package com.cjburkey.claimchunk.integration.lwc;

import com.cjburkey.claimchunk.ClaimChunk;
import com.cjburkey.claimchunk.Utils;
import com.cjburkey.claimchunk.i18n.V2JsonMessages;
import com.griefcraft.lwc.LWC;
import com.griefcraft.scripting.JavaModule;
import com.griefcraft.scripting.event.LWCProtectionRegisterEvent;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class LWCModule extends JavaModule {

    private final @NotNull ClaimChunk claimChunk;

    public LWCModule(@NotNull ClaimChunk claimChunk) {
        this.claimChunk = claimChunk;
    }

    protected void register() {
        LWC.getInstance().getModuleLoader().registerModule(claimChunk, this);
    }

    protected static void unregister(ClaimChunk claimChunk) {
        LWC.getInstance().getModuleLoader().removeModules(claimChunk);
    }

    @Override
    public void onRegisterProtection(LWCProtectionRegisterEvent event) {
        if (event == null || event.isCancelled()) {
            return;
        }

        UUID owner = claimChunk.getChunkHandler().getOwner(event.getBlock().getChunk());
        if (owner == null) {
            return;
        }
        Player executingPlayer = event.getPlayer();
        // due diligence
        if (executingPlayer == null) {
            Utils.warn("Apparently, getPlayer() can be null from LWCProtectionRegisterEvent event");
            return;
        }
        UUID executor = executingPlayer.getUniqueId();

        // Cancel if the container is in someone else's chunks
        if (!executor.equals(owner)) {
            Utils.debug("Player attempted to register LWC in someone else's chunk");
            V2JsonMessages.sendLWCBlockedMessage(executingPlayer, claimChunk, owner);
            event.setCancelled(true);
        }
    }
}
