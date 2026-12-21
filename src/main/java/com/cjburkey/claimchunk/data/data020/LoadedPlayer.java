package com.cjburkey.claimchunk.data.data020;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Contains data associated with a player that has joined with ClaimChunk.
 *
 * @since 0.2.0
 */
public class LoadedPlayer {

    public final UUID uuid;
    public String username;
    public @Nullable String chunkName;
    public long lastOnlineTime;

    public LoadedPlayer(
            @NotNull UUID uuid,
            @NotNull String username,
            @Nullable String chunkName,
            long lastOnlineTime) {
        this.uuid = uuid;
        this.username = username;
        this.chunkName = chunkName;
        this.lastOnlineTime = lastOnlineTime;
    }
}
