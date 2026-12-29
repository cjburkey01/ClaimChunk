package com.cjburkey.claimchunk.data.data020;

import com.cjburkey.claimchunk.CCLog;
import com.cjburkey.claimchunk.chunk.ChunkPos;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

/**
 * Provides methods to interact with the ClaimChunk database or access the underlying connection.
 *
 * @since 0.2.0
 */
public record DBInterface(@NotNull DBConnection db) {

    /**
     * Retrieve all chunks within the provided range that have been claimed, and their owners. The
     * world name must match between the two ChunkPos instances, otherwise an empty map will be
     * returned.
     *
     * @param startPos The starting chunk
     * @param endPosInc The ending chunk, inclusive.
     * @return A HashMap of claimed chunks to their owners.
     */
    public @NotNull Map<ChunkPos, UUID> getClaimedChunksInRange(
            @NotNull ChunkPos startPos, @NotNull ChunkPos endPosInc) throws SQLException {
        var outputMap = new HashMap<ChunkPos, UUID>();
        if (!startPos.world().equals(endPosInc.world())) {
            CCLog.error(
                    "ChunkPos worlds passed to retrieveClaimedChunksInRange do not match! {} to {}",
                    startPos.world(),
                    endPosInc.world());
            return outputMap;
        }

        String sql =
                """
                    SELECT (`chunk_x`, `chunk_z`, `owner_uuid`) FROM `chunks`
                    WHERE `world_name` LIKE ?
                        AND `chunk_x` > ?
                        AND `chunk_z` > ?
                        AND `chunk_x` <= ?
                        AND `chunk_z` <= ?;
                """;
        try (var stmt = db.getConnection().prepareStatement(sql)) {
            int paramIndex = writeChunkPos(stmt, 1, startPos);
            stmt.setInt(paramIndex++, endPosInc.x());
            stmt.setInt(paramIndex, endPosInc.z());
            var results = stmt.executeQuery();

            while (results.next()) {
                var chunkPos = readChunkPos(results);
                var ownerUuid = readUuidCol(results, "owner_uuid");
                if (ownerUuid != null) {
                    outputMap.put(chunkPos, ownerUuid);
                }
            }
        }

        return outputMap;
    }

    /**
     * Retrieve the owner of a single chunk.
     *
     * @param chunkPos The position of the chunk to query.
     * @return The UUID of the owner of the chunk, or {@code null} if the chunk is not owned.
     * @throws SQLException Any error that occurs during the query process.
     */
    public @Nullable UUID getChunkOwner(@NotNull ChunkPos chunkPos) throws SQLException {
        String sql =
                """
                    SELECT (`owner_uuid`) FROM `chunks`
                    WHERE `world_name` LIKE ?
                        AND `chunk_x` = ?
                        AND `chunk_z` = ?;
                """;
        try (var stmt = db.getConnection().prepareStatement(sql)) {
            writeChunkPos(stmt, 1, chunkPos);
            var results = stmt.executeQuery();
            if (results.next()) {
                return readUuidCol(results, "owner_uuid");
            }
            return null;
        }
    }

    /**
     * Retrieve all joined players from the database.
     *
     * @return Non-null list of players.
     * @throws SQLException Any error that occurs reading the SQLite data.
     */
    public @NotNull List<LoadedPlayer> getAllPlayers() throws SQLException {
        var outputList = new ArrayList<LoadedPlayer>();
        String sql =
                """
                    SELECT * FROM `players`;
                """;
        try (var stmt = db.getConnection().prepareStatement(sql)) {
            var results = stmt.executeQuery();
            while (results.next()) {
                var uuid = readUuidCol(results, "uuid");
                if (uuid == null) continue;
                var username = results.getString("username");
                var chunkName = results.getString("chunk_name");
                if (results.wasNull()) {
                    chunkName = null;
                }
                var lastOnlineTime = results.getLong("last_online_time");

                outputList.add(new LoadedPlayer(uuid, username, chunkName, lastOnlineTime));
            }
            return outputList;
        }
    }

    /**
     * Retrieve all permissions set by players that target all other players in all of the owner's
     * chunks (by default).
     *
     * @return Non-null list of players.
     * @throws SQLException Any error that occurs reading the SQLite data.
     */
    public @NotNull List<LoadedPermission> getAllGlobalPermissions() throws SQLException {
        var outputList = new ArrayList<LoadedPermission>();
        String sql =
                """
                    SELECT * FROM `permissions`
                    WHERE `chunk_id`=NULL
                        AND `player_uuid`=NULL;
                """;
        try (var stmt = db.getConnection().prepareStatement(sql)) {
            var results = stmt.executeQuery();
            while (results.next()) {
                var ownerUuid = readUuidCol(results, "owner_uuid");
                if (ownerUuid == null) continue;
                var flagName = results.getString("flag_name");
                var enabled = results.getBoolean("enabled");
                outputList.add(
                        new LoadedPermission(
                                new PermissionKey(ownerUuid, null, null, flagName), enabled));
            }
            return outputList;
        }
    }

    /**
     * Retrieve all permissions assigned by other players to the target player that apply to all the
     * owning players' chunks.
     *
     * @param targetPlayerUuid The UUID of the target.
     * @return Non-null list of permissions.
     * @throws SQLException Any error that occurs reading the SQLite data.
     */
    public @NotNull List<LoadedPermission> getAllGlobalPermissionsForTarget(
            @NotNull UUID targetPlayerUuid) throws SQLException {
        var outputList = new ArrayList<LoadedPermission>();
        String sql =
                """
                    SELECT * FROM `permissions`
                    WHERE `chunk_id`=NULL
                        AND `player_uuid` LIKE ?;
                """;
        try (var stmt = db.getConnection().prepareStatement(sql)) {
            stmt.setString(1, targetPlayerUuid.toString());

            var results = stmt.executeQuery();
            while (results.next()) {
                var ownerUuid = readUuidCol(results, "owner_uuid");
                if (ownerUuid == null) continue;
                var flagName = results.getString("flag_name");
                var enabled = results.getBoolean("enabled");

                outputList.add(
                        new LoadedPermission(
                                new PermissionKey(ownerUuid, null, targetPlayerUuid, flagName),
                                enabled));
            }
            return outputList;
        }
    }

    /**
     * Retrieve all permissions related to the given chunk. This will include permissions set by the
     * owner targeting all players as well as targeting particular players.
     *
     * @param chunkPos The chunk.
     * @return Non-null list of permissions.
     * @throws SQLException Any error that occurs reading the SQLite data.
     */
    public @NotNull List<LoadedPermission> getAllPermissionsForChunk(@NotNull ChunkPos chunkPos)
            throws SQLException {
        var outputList = new ArrayList<LoadedPermission>();

        String sql =
                """
                    SELECT * FROM `permissions`
                    INNER JOIN `chunks` ON `permissions`.`chunk_id`=`chunks`.`id`
                    WHERE `chunks`.`world_name` LIKE ?
                        AND `chunks`.`chunk_x`=?
                        AND `chunks`.`chunk_z`=?;
                """;
        // Load all player-specific and global permissions for this chunk.
        try (var stmt = db.getConnection().prepareStatement(sql)) {
            writeChunkPos(stmt, 1, chunkPos);

            var results = stmt.executeQuery();
            while (results.next()) {
                var ownerUuid = readUuidCol(results, "owner_uuid");
                var targetUuid = readUuidCol(results, "player_uuid");
                if (ownerUuid == null) continue;
                var flagName = results.getString("flag_name");
                var enabled = results.getBoolean("enabled");

                outputList.add(
                        new LoadedPermission(
                                new PermissionKey(ownerUuid, chunkPos, targetUuid, flagName),
                                enabled));
            }
        }

        return outputList;
    }

    /**
     * Insert a new player or update the player's information.
     *
     * @param player The new player data.
     * @throws SQLException Any error that occurs reading the SQLite data.
     */
    public void insertOrUpdatePlayer(LoadedPlayer player) throws SQLException {
        String sql =
                """
                    INSERT INTO `players` (`uuid`, `username`, `chunk_name`, `last_online_time`)
                    VALUES (?, ?, ?, ?)
                    ON CONFLICT(`key`) DO UPDATE SET
                        `username`=excluded.`username`,
                        `chunk_name`=excluded.`chunk_name`,
                        `last_online_time`=excluded.`last_online_time`;
                """;
        try (var stmt = db.getConnection().prepareStatement(sql)) {
            stmt.setString(1, player.uuid.toString());
            stmt.setString(2, player.username);
            stmt.setString(3, player.chunkName);
            stmt.setLong(4, player.lastOnlineTime);
            stmt.execute();
        }
    }

    /**
     * Enable or disable a particular permission.
     *
     * @param permissionKey The permission chunk, target, and flag name.
     * @param enabled {@code true} to enable the flag, or {@code false} to disable.
     */
    public void setPermission(@NotNull PermissionKey permissionKey, boolean enabled) {
        // TODO: REMOVE EXISTING PERMISSION IF EXISTS.
        //       ADD NEW PERMISSION.
    }

    /**
     * Clear the given permission (revert to default).
     *
     * @param permissionKey The permission chunk, target, and flag name.
     */
    public void clearPermission(@NotNull PermissionKey permissionKey) {}

    // -- HELPERS -- //

    /**
     * Retrieve and parse a UUID from the provided result set with the given column name.
     *
     * @param results The ResultSet from which to read.
     * @param columnName The name of the UUID column in this table.
     * @return The UUID, or {@code null} if the UUID could not be parsed.
     * @throws SQLException Any error that occurs reading the UUID string.
     */
    public @Nullable UUID readUuidCol(@NotNull ResultSet results, @NotNull String columnName)
            throws SQLException {
        var uuidStr = results.getString(columnName);
        if (uuidStr == null || results.wasNull()) {
            return null;
        }
        try {
            return UUID.fromString(uuidStr);
        } catch (Exception e) {
            CCLog.error("Failed to parse UUID \"{}\"", uuidStr);
        }
        return null;
    }

    /**
     * Read a chunk position from the current row in a {@link ResultSet}. Make sure to call {@link
     * ResultSet#next()} first!.
     *
     * @param results The ResultSet from which to read the chunk position.
     * @return The chunk position
     * @throws SQLException An error retrieving the result columns.
     */
    public @NotNull ChunkPos readChunkPos(@NotNull ResultSet results) throws SQLException {
        String worldName = results.getString("world_name");
        int x = results.getInt("chunk_x");
        int z = results.getInt("chunk_z");
        return new ChunkPos(worldName, x, z);
    }

    /**
     * Write a {@link ChunkPos} into the prepared statement parameters, starting at the provided
     * parameter index.
     *
     * @param stmt The statement into which to write.
     * @param paramIndex The index of the world name parameter.
     * @param chunkPos The position to write into the statement.
     * @return The index of the next column after the chunk Z coordinate.
     * @throws SQLException Any error that occurs setting the parameters.
     */
    public int writeChunkPos(
            @NotNull PreparedStatement stmt, int paramIndex, @NotNull ChunkPos chunkPos)
            throws SQLException {
        stmt.setString(paramIndex++, chunkPos.world());
        stmt.setInt(paramIndex++, chunkPos.x());
        stmt.setInt(paramIndex++, chunkPos.z());
        return paramIndex;
    }
}
