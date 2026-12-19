package com.cjburkey.claimchunk.data.data020.migration;

import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * @since 0.2.0
 */
class Migration0 implements IMigration {
    @Override
    public boolean perform(@NotNull Connection connection) throws SQLException {
        return createPlayersTable(connection)
                && createPlayerOptionsTable(connection)
                && createChunksTable(connection)
                && createPermTable(connection);
    }

    private boolean createPlayersTable(@NotNull Connection connection) throws SQLException {
        try (var stmt =
                connection.prepareStatement(
                        """
                            CREATE TABLE IF NOT EXISTS `players` (
                                `uuid` TEXT PRIMARY KEY NOT NULL,       -- Player UUID is stored as a string because it's easier
                                `username` TEXT NOT NULL,               -- Last seen IGN for the player
                                `chunk_name` TEXT,                      -- Optional chunk name to override username
                                `last_online_time` INTEGER NOT NULL     -- Last online time, in Unix epoch MS
                            ) STRICT;
                        """)) {
            stmt.execute();
            return true;
        }
    }

    private boolean createPlayerOptionsTable(@NotNull Connection connection) throws SQLException {
        try (var stmt =
                connection.prepareStatement(
                        """
                            CREATE TABLE IF NOT EXISTS `player_settings` (
                                `player_uuid` TEXT NOT NULL REFERENCES `players`(`uuid`),
                                `option_name` TEXT NOT NULL,
                                `option_value` TEXT NOT NULL,
                                -- Composite key
                                PRIMARY KEY (`player_uuid`, `option_name`)
                            ) STRICT;
                        """)) {
            stmt.execute();
            return true;
        }
    }

    private boolean createChunksTable(@NotNull Connection connection) throws SQLException {
        try (var stmt =
                connection.prepareStatement(
                        """
                            CREATE TABLE IF NOT EXISTS `chunks` (
                                `id` INTEGER PRIMARY KEY NOT NULL,                          -- Singular ID to make life easier.
                                `world_name` TEXT NOT NULL,
                                `chunk_x` INTEGER NOT NULL,                                 -- Store chunk position as two integers.
                                `chunk_z` INTEGER NOT NULL,
                                `owner_uuid` TEXT NOT NULL REFERENCES `players`(`uuid`),    -- UUID references the player table.
                                -- Mark x,z as unique
                                UNIQUE (`world_name`, `chunk_x`, `chunk_z`) ON CONFLICT REPLACE
                            ) STRICT;
                        """)) {
            stmt.execute();
            return true;
        }
    }

    private boolean createPermTable(@NotNull Connection connection) throws SQLException {
        try (var stmt =
                connection.prepareStatement(
                        """
                            CREATE TABLE IF NOT EXISTS `permissions` (
                                `owner_uuid` TEXT NOT NULL REFERENCES `players`(`uuid`),
                                `flag_name` TEXT NOT NULL,
                                `chunk_id` INTEGER REFERENCES `chunks`(`id`),       -- NULL if this permission is applied to all chunks.
                                `player_uuid` TEXT REFERENCES `players`(`uuid`),    -- NULL if this permission is applied to all players.
                                `enabled` INTEGER NOT NULL,
                                -- Composite primary key
                                PRIMARY KEY (`owner_uuid`, `flag_name`, `chunk_id`, `player_uuid`)
                            ) STRICT;
                        """)) {
            stmt.execute();
        }
        return true;
    }
}
