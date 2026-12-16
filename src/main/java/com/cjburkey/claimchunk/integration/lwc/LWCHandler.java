package com.cjburkey.claimchunk.integration.lwc;

import com.cjburkey.claimchunk.ClaimChunk;
import com.cjburkey.claimchunk.api.IClaimChunkPlugin;

import lombok.Getter;

import org.bukkit.Chunk;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class LWCHandler {

    @Getter private static boolean lwcPresent = false;

    public static boolean initLWC(@NotNull IClaimChunkPlugin claimChunk) {
        try {
            if (claimChunk.getConfigHandler().getPreventProtectionCreationInOtherPlayersChunks()) {
                new LWCModule((ClaimChunk) claimChunk).register();
            }
            lwcPresent = true;
            return true;
        } catch (NoClassDefFoundError ignored) {
        }
        return false;
    }

    public static boolean removeLwcModules(ClaimChunk claimChunk) {
        try {
            LWCApi.unregister(claimChunk);
            return true;
        } catch (NoClassDefFoundError ignored) {
        }
        return false;
    }

    public static boolean lwcPresentAndChunkContainsProtectionsByOtherPlayer(
            Chunk chunk, Player claimer) {
        if (!lwcPresent) {
            return false;
        }
        try {
            return LWCApi.containsProtectionsByPlayersOtherThan(chunk, claimer);
        } catch (NoClassDefFoundError ignored) {
        }
        return false;
    }
}
