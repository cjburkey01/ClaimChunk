package com.cjburkey.claimchunk.data.data020;

import com.cjburkey.claimchunk.chunk.ChunkPos;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Represents a particular flag assignment.
 *
 * @param owner The player who sets this permission.
 * @param relevantChunk The chunk this permission is applied in, or {@code null} to apply to all of
 *     {@code owner}'s chunks.
 * @param relevantPlayer The target player, or {@code null} to apply to all players within the
 *     {@code owner}'s chunk/chunks.
 * @param flagName The name of the permission flag.
 * @since 0.2.0
 */
public record PermissionKey(
        @NotNull UUID owner,
        @Nullable ChunkPos relevantChunk,
        @Nullable UUID relevantPlayer,
        @NotNull String flagName) {}
