package com.cjburkey.claimchunk.layer;

import com.cjburkey.claimchunk.CCLog;
import com.cjburkey.claimchunk.ClaimChunk;
import com.cjburkey.claimchunk.api.IClaimChunkPlugin;
import com.cjburkey.claimchunk.api.layer.IClaimChunkLayer;
import com.cjburkey.claimchunk.integration.lwc.LWCHandler;
import com.cjburkey.claimchunk.service.prereq.claim.LWCInChunkPrereq;

public class LWCInitLayer implements IClaimChunkLayer {
    @Override
    public boolean onEnable(IClaimChunkPlugin claimChunk) {
        if (LWCHandler.initLWC(claimChunk)) {
            CCLog.info("Added LWC module");
            // Make sure players' claims don't contain any other players' LWC-protected blocks or
            // entities, assuming LWC is present and that config option is enabled
            if (LWCHandler.getLwcPresent()
                    && claimChunk
                            .getConfigHandler()
                            .getPreventClaimsWithOtherPlayerLWCProtections()) {
                CCLog.info(
                        "Enabling prevention of claiming chunks with any LWC protections created by"
                                + " any player other than the executing player.");
                CCLog.info(
                        "I haven't tested, but this option may be somewhat slow, as it makes a"
                                + " database call to find any protected blocks");
                claimChunk
                        .getPrereqHandlerLayer()
                        .getClaimPrereqChecker()
                        .prereqs
                        .add(new LWCInChunkPrereq());
            }
            return true;
        } else {
            CCLog.info("LWC not installed, skipping integration");
        }
        return false;
    }

    @Override
    public void onDisable(IClaimChunkPlugin claimChunk) {
        if (LWCHandler.removeLwcModules((ClaimChunk) claimChunk)) {
            CCLog.info("Removed LWC module");
        }
    }

    @Override
    public int getOrderId() {
        return 0;
    }
}
