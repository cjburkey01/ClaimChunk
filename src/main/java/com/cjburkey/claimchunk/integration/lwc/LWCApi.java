package com.cjburkey.claimchunk.integration.lwc;

import com.cjburkey.claimchunk.CCLog;
import com.cjburkey.claimchunk.ClaimChunk;
import com.griefcraft.lwc.LWC;
import com.griefcraft.model.Protection;

import org.bukkit.Chunk;
import org.bukkit.entity.Player;

import java.util.List;

public final class LWCApi {

    static void unregister(ClaimChunk claimChunk) {
        LWC.getInstance().getModuleLoader().removeModules(claimChunk);
    }

    static boolean containsProtectionsByPlayersOtherThan(Chunk chunk, Player claimer) {
        int startX = chunk.getX() << 4;
        int startY = chunk.getWorld().getMinHeight();
        int startZ = chunk.getZ() << 4;
        // Inclusive range
        int endX = startX + 15;
        int endY = chunk.getWorld().getMaxHeight();
        int endZ = startZ + 15;
        CCLog.debug(
                "Checking for LWC protections between {},{},{} and {},{},{}",
                startX,
                startY,
                startZ,
                endX,
                endY,
                endZ);

        // Get all protections within this chunk
        // Theoretically, this should also include protected entities like item frames, but I don't
        // have a second account to test!
        List<Protection> protectionsInChunk =
                LWC.getInstance()
                        .getPhysicalDatabase()
                        .loadProtections(
                                chunk.getWorld().getName(),
                                startX,
                                endX,
                                startY,
                                endY,
                                startZ,
                                endZ);
        for (var protection : protectionsInChunk) {
            // I think I have to use this method instead of `isOwner`?
            if (!protection.isRealOwner(claimer)) {
                return true;
            }
        }
        return false;
    }
}
