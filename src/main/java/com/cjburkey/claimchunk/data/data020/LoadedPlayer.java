package com.cjburkey.claimchunk.data.data020;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class LoadedPlayer {

    public final UUID uuid;
    public String username;
    public @Nullable String chunkName;
    public long lastOnlineTime;
    public int extraClaims;
    public boolean receiveAlerts;

    public LoadedPlayer(
            @NotNull UUID uuid,
            @NotNull String username,
            @Nullable String chunkName,
            long lastOnlineTime,
            int extraClaims,
            boolean receiveAlerts) {
        this.uuid = uuid;
        this.username = username;
        this.chunkName = chunkName;
        this.lastOnlineTime = lastOnlineTime;
        this.extraClaims = extraClaims;
        this.receiveAlerts = receiveAlerts;
    }
}
