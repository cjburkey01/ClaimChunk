package com.cjburkey.claimchunk.layer;

import com.cjburkey.claimchunk.ClaimChunk;
import com.cjburkey.claimchunk.Utils;
import com.cjburkey.claimchunk.api.IClaimChunkPlugin;
import com.cjburkey.claimchunk.api.layer.IClaimChunkLayer;
import com.cjburkey.claimchunk.integration.lwc.LWCHandler;
import com.cjburkey.claimchunk.service.prereq.claim.LWCInChunkPrereq;

public class LWCInitLayer implements IClaimChunkLayer {
    @Override
    public boolean onEnable(IClaimChunkPlugin claimChunk) {
        if (LWCHandler.initLWC(claimChunk)) {
            Utils.log("Added LWC module");
            // Make sure players' claims don't contain any other players' LWC-protected blocks or
            // entities, assuming LWC is present and that config option is enabled
            if (LWCHandler.getLwcPresent()
                    && claimChunk
                            .getConfigHandler()
                            .getPreventClaimsWithOtherPlayerLWCProtections()) {
                Utils.log(
                        "Enabling prevention of claiming chunks with any LWC protections created by"
                                + " any player other than the executing player.");
                Utils.log(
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
            Utils.log("LWC not installed, skipping integration");
        }
        return false;
    }

    @Override
    public void onDisable(IClaimChunkPlugin claimChunk) {
        if (LWCHandler.removeLwcModules((ClaimChunk) claimChunk)) {
            Utils.log("Removed LWC module");
        }
    }

    @Override
    public int getOrderId() {
        return 0;
    }
}
