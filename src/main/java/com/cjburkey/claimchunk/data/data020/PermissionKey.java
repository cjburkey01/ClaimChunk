package com.cjburkey.claimchunk.data.data020;

import com.cjburkey.claimchunk.chunk.ChunkPos;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public record PermissionKey(
        @NotNull UUID owner,
        @Nullable ChunkPos relevantChunk,
        @Nullable UUID relevantPlayer,
        @NotNull String flagName) {}
