package com.cjburkey.claimchunk.data.data020;

import com.cjburkey.claimchunk.chunk.ChunkPos;

import org.jetbrains.annotations.NotNull;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.UUID;

/**
 * @since 0.2.0
 */
public class CachingDataHandler {

    private static final int CHUNK_LOAD_RADIUS = 1;

    private final DBInterface dbInterface;

    private final HashMap<UUID, LoadedPlayer> players = new HashMap<>();
    private final HashMap<PermissionKey, Boolean> permissions = new HashMap<>();
    private final HashMap<ChunkPos, UUID> chunkOwners = new HashMap<>();

    public CachingDataHandler(@NotNull DBInterface dbInterface) {
        this.dbInterface = dbInterface;
    }

    /** Load all the joined players into memory; to be called by ClaimChunk during loading. */
    public void loadPlayers() throws SQLException {
        dbInterface.getAllPlayers().forEach(ply -> players.put(ply.uuid, ply));
    }

    /** Load all players' global permissions; to be called by ClaimChunk during loading. */
    public void loadGlobalPerms() throws SQLException {
        dbInterface
                .getAllGlobalPermissions()
                .forEach(perm -> permissions.put(perm.permissionKey(), perm.enabled()));
    }

    /**
     * Load all permissions granted for the given player by other players (globally).
     *
     * @param targetPlayer The player for whom to load relevant flag data.
     */
    public void loadOtherPlayersFlagsForPlayer(@NotNull UUID targetPlayer) throws SQLException {
        dbInterface
                .getAllGlobalPermissionsForTarget(targetPlayer)
                .forEach(perm -> permissions.put(perm.permissionKey(), perm.enabled()));
    }

    /**
     * This method performs the inverse of {@link #loadOtherPlayersFlagsForPlayer(UUID)}, to be
     * called when the target player logs off.
     *
     * @param targetPlayer The player for whom to load relevant flag data.
     */
    public void unloadOtherPlayersFlagsForPlayer(@NotNull UUID targetPlayer) throws SQLException {
        dbInterface
                .getAllGlobalPermissionsForTarget(targetPlayer)
                .forEach(perm -> permissions.remove(perm.permissionKey()));
    }

    /**
     * Load the given chunk's flags relevant only to all players in this chunk
     *
     * @param chunkPos The chunk to load.
     */
    public void loadChunkFlags(@NotNull ChunkPos chunkPos) throws SQLException {
        dbInterface
                .getAllPermissionsForChunk(chunkPos)
                .forEach(perm -> permissions.put(perm.permissionKey(), perm.enabled()));
    }

    /**
     * Performs the inverse of {@link #loadChunkFlags(ChunkPos)}.
     *
     * @param chunkPos The chunk to load.
     */
    public void unloadChunkFlags(@NotNull ChunkPos chunkPos) throws SQLException {
        dbInterface
                .getAllPermissionsForChunk(chunkPos)
                .forEach(perm -> permissions.remove(perm.permissionKey()));
    }

    /**
     * Load the chunks around the player within a radius
     *
     * @param chunkPos The position of the chunk
     */
    public void loadChunksAndFlagsAroundPlayer(@NotNull ChunkPos chunkPos) throws SQLException {
        ChunkPos start =
                new ChunkPos(
                        chunkPos.world(),
                        chunkPos.x() - CHUNK_LOAD_RADIUS,
                        chunkPos.z() - CHUNK_LOAD_RADIUS);
        ChunkPos end =
                new ChunkPos(
                        chunkPos.world(),
                        chunkPos.x() + CHUNK_LOAD_RADIUS,
                        chunkPos.z() + CHUNK_LOAD_RADIUS);
        var chunksInRange = dbInterface.getClaimedChunksInRange(start, end);
        chunkOwners.putAll(chunksInRange);
        for (var claimedChunkPos : chunksInRange.keySet()) {
            loadChunkFlags(claimedChunkPos);
        }
    }
}
