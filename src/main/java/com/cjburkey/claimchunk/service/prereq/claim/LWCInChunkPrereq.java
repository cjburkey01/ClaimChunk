package com.cjburkey.claimchunk.service.prereq.claim;

import com.cjburkey.claimchunk.integration.lwc.LWCHandler;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class LWCInChunkPrereq implements IClaimPrereq {

    @Override
    public int getWeight() {
        return 800;
    }

    @Override
    public boolean getPassed(@NotNull PrereqClaimData data) {
        return !LWCHandler.lwcPresentAndChunkContainsProtectionsByOtherPlayer(
                data.chunk, data.player);
    }

    @Override
    public Optional<String> getErrorMessage(@NotNull PrereqClaimData data) {
        return Optional.of(data.claimChunk.getMessages().claimHasOtherPlayersLwc);
    }
}
