package com.cjburkey.claimchunk.data.data020;

import com.cjburkey.claimchunk.Utils;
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
public record DBInterface(@NotNull DBHelper db) {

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
            Utils.err(
                    "ChunkPos worlds passed to retrieveClaimedChunksInRange do not match! %s to %s",
                    startPos.world(), endPosInc.world());
            return outputMap;
        }

        try (var stmt =
                db.getConnection()
                        .prepareStatement(
                                """
                                    SELECT (`chunk_x`, `chunk_z`, `owner_uuid`) FROM `chunks`
                                    WHERE `world_name` LIKE ? AND `chunk_x` > ? AND `chunk_z` > ? AND `chunk_x` <= ? AND `chunk_z` <= ?;
                                """)) {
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
        try (var stmt =
                db.getConnection()
                        .prepareStatement(
                                """
                                    SELECT (`owner_uuid`) FROM `chunks` WHERE `world_name` LIKE ? AND `chunk_x` = ? AND `chunk_z` = ?;
                                """)) {
            writeChunkPos(stmt, 1, chunkPos);
            var results = stmt.executeQuery();
            if (results.next()) {
                return readUuidCol(results, "owner_uuid");
            }
            return null;
        }
    }

    public @NotNull List<LoadedPlayer> getAllPlayers() throws SQLException {
        var outputList = new ArrayList<LoadedPlayer>();
        try (var stmt =
                db.getConnection()
                        .prepareStatement(
                                """
                                    SELECT * FROM `players`;
                                """)) {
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
                var extraClaims = results.getInt("extra_claims");
                var receiveAlerts = results.getBoolean("receive_alerts");

                outputList.add(
                        new LoadedPlayer(
                                uuid,
                                username,
                                chunkName,
                                lastOnlineTime,
                                extraClaims,
                                receiveAlerts));
            }
            return outputList;
        }
    }

    public @NotNull List<LoadedPermission> getAllGlobalPermissions() throws SQLException {
        var outputList = new ArrayList<LoadedPermission>();
        try (var stmt =
                db.getConnection()
                        .prepareStatement(
                                """
                                    SELECT * FROM `permissions_global`;
                                """)) {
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

    public @NotNull List<LoadedPermission> getAllGlobalPermissionsForTarget(
            @NotNull UUID targetPlayerUuid) throws SQLException {
        var outputList = new ArrayList<LoadedPermission>();
        try (var stmt =
                db.getConnection()
                        .prepareStatement(
                                """
                                    SELECT * FROM `permissions_player` WHERE `player_uuid` LIKE ?;
                                """)) {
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

    public @NotNull List<LoadedPermission> getAllPermissionsForChunk(@NotNull ChunkPos chunkPos)
            throws SQLException {
        var outputList = new ArrayList<LoadedPermission>();

        // Load for-all-players permissions for this chunk
        try (var stmt =
                db.getConnection()
                        .prepareStatement(
                                """
                                    SELECT * FROM `permissions_chunk`
                                    INNER JOIN `chunks` ON `permissions_chunk`.`chunk_id`=`chunks`.`id`
                                    WHERE `chunks`.`world_name` LIKE ? AND `chunks`.`chunk_x`=? AND `chunks`.`chunk_z`=?;
                                """)) {
            writeChunkPos(stmt, 1, chunkPos);

            var results = stmt.executeQuery();
            while (results.next()) {
                var ownerUuid = readUuidCol(results, "owner_uuid");
                if (ownerUuid == null) continue;
                var flagName = results.getString("flag_name");
                var enabled = results.getBoolean("enabled");

                outputList.add(
                        new LoadedPermission(
                                new PermissionKey(ownerUuid, chunkPos, null, flagName), enabled));
            }
        }

        // Load all player-specific permissions for this chunk.
        try (var stmt =
                db.getConnection()
                        .prepareStatement(
                                """
                                    SELECT * FROM `permissions_granular`
                                    INNER JOIN `chunks` ON `permissions_granular`.`chunk_id`=`chunks`.`id`
                                    WHERE `chunks`.`world_name` LIKE ? AND `chunks`.`chunk_x`=? AND `chunks`.`chunk_z`=?;
                                """)) {
            writeChunkPos(stmt, 1, chunkPos);

            var results = stmt.executeQuery();
            while (results.next()) {
                var ownerUuid = readUuidCol(results, "owner_uuid");
                var targetUuid = readUuidCol(results, "player_uuid");
                if (ownerUuid == null || targetUuid == null) continue;
                var flagName = results.getString("flag_name");
                var enabled = results.getBoolean("enabled");

                outputList.add(
                        new LoadedPermission(
                                new PermissionKey(ownerUuid, chunkPos, targetUuid, flagName),
                                enabled));
            }
        }
    }

    public void insertOrUpdatePlayer(LoadedPlayer player) throws SQLException {
        try (var stmt =
                db.getConnection()
                        .prepareStatement(
                                """
                                    INSERT INTO `players` (`uuid`, `username`, `chunk_name`, `last_online_time`, `extra_claims`, `receive_alerts`)
                                    VALUES (?, ?, ?, ?, ?, ?)
                                    ON CONFLICT(`key`) DO UPDATE SET
                                        `username`=excluded.`username`,
                                        `chunk_name`=excluded.`chunk_name`,
                                        `last_online_time`=excluded.`last_online_time`,
                                        `extra_claims`=excluded.`extra_claims`,
                                        `receive_alerts`=excluded.`receive_alerts`;
                                """)) {
            stmt.setString(1, player.uuid.toString());
            stmt.setString(2, player.username);
            stmt.setString(3, player.chunkName);
            stmt.setLong(4, player.lastOnlineTime);
            stmt.setInt(5, player.extraClaims);
            stmt.setBoolean(6, player.receiveAlerts);
            stmt.execute();
        }
    }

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
        try {
            return UUID.fromString(uuidStr);
        } catch (Exception e) {
            Utils.err("Failed to parse UUID \"%s\"", uuidStr);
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
