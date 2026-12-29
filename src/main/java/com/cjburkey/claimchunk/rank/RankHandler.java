package com.cjburkey.claimchunk.rank;

import com.cjburkey.claimchunk.CCLog;
import com.cjburkey.claimchunk.ClaimChunk;
import com.cjburkey.claimchunk.data.JsonConfig;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.io.File;

// TODO: REPLACE WITH PER-PLAYER AMOUNT OF CHUNKS!
//       IT'S JUST BETTER ALL AROUND!
public class RankHandler {

    // Info!
    private static final String RANK_FILE_HELP =
            """
            This file lists all of the ranks for claimchunk.
            For more information, see this wiki page:
            https://github.com/cjburkey01/ClaimChunk/wiki/Ranks-System\
            """;

    private final JsonConfig<Rank> ranks;
    private final ClaimChunk claimChunk;

    public RankHandler(File file, ClaimChunk claimChunk) {
        ranks = new JsonConfig<>(Rank[].class, file, true);
        this.claimChunk = claimChunk;
    }

    public void readFromDisk() {
        try {
            ranks.reloadData();
        } catch (Exception e) {
            CCLog.error("There was an error reading rank data!");
            CCLog.error("This means ranks WILL NOT WORK!");
            CCLog.error("Error: \"{}\"", e.getMessage());
        }
        for (Rank rank : ranks) {
            if (rank.claims < 1) rank.claims = 1;
            rank.getPerm();
        }
        if (!ranks.file.exists()) {
            // Create the example ranks file
            ranks.addData(new Rank("some_random_example_rank", 100));
            ranks.addData(new Rank("another_random_example_rank", 200));
        }
        try {
            // Save with the info header comment
            ranks.saveData(RANK_FILE_HELP);
        } catch (Exception e) {
            CCLog.error("Failed to save rank data!");
            CCLog.error("This means ranks WILL BE DELETED!!!");
            CCLog.error("Error:");
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
            CCLog.error("Current rank print: \"\"", ranks.toString());
        }
    }

    public int getMaxClaimsForPlayer(@Nullable Player player) {
        int defaultMax = claimChunk.getConfigHandler().getDefaultMaxChunksClaimed();
        if (defaultMax <= 0) {
            defaultMax = Integer.MAX_VALUE;
        }
        if (player == null) {
            return defaultMax;
        }

        int maxClaims = -1;
        boolean hadRank = false;
        for (Rank rank : ranks) {
            // Don't use Utils.hasPerm because it returns true for admins!
            if (player.hasPermission(rank.getPerm())) {
                if (rank.claims <= 0) return -1;
                maxClaims = Integer.max(maxClaims, rank.claims);
                hadRank = true;
            }
        }

        // All that work, and this is the load-bearing line :)
        int preExtra = hadRank ? maxClaims : defaultMax;
        return preExtra + claimChunk.getPlayerHandler().getMaxClaims(player.getUniqueId());
    }
}
