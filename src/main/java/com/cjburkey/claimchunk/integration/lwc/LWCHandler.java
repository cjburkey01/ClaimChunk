package com.cjburkey.claimchunk.integration.lwc;

import com.cjburkey.claimchunk.ClaimChunk;

import org.jetbrains.annotations.NotNull;

public final class LWCHandler {

    public static boolean registerLwcModule(@NotNull ClaimChunk claimChunk) {
        try {
            new LWCModule(claimChunk).register();
            return true;
        } catch (NoClassDefFoundError ignored) {
        }
        return false;
    }

    public static boolean removeLwcModules(ClaimChunk claimChunk) {
        try {
            LWCModule.unregister(claimChunk);
            return true;
        } catch (NoClassDefFoundError ignored) {
        }
        return false;
    }
}
