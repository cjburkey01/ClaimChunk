package com.cjburkey.claimchunk.data.data020.migration;

import com.cjburkey.claimchunk.CCLog;

import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * @since 0.2.0
 */
public class MigrationHandler {

    // Array of all migrations that exist. DO NOT RE-ORDER!
    // Migration number is determined by the index in this array!
    private static final IMigration[] migrations =
            new IMigration[] {
                new Migration0(),
            };

    /**
     * Execute any migrations that need to happen based on the revision reported by the database.
     *
     * @param connection Connection to the SQLite database file.
     * @throws SQLException Any exceptions that occur in the revisions or checking/updating the
     *     revision row.
     */
    public static void performNecessaryMigrations(@NotNull Connection connection)
            throws SQLException {
        CCLog.info("Checking for database migrations to perform");

        // Loop over all migrations that need to happen
        int currentRevision = getDatabaseRevision(connection);
        CCLog.debug(
                "Current database revision: {} | Total number: {}",
                currentRevision,
                migrations.length);
        for (int i = currentRevision; i < migrations.length; i++) {
            CCLog.info("Performing database migration #{}", i);
            if (!migrations[i].perform(connection)) {
                CCLog.error("Halting migration manager because an error occurred!");
                throw new SQLException("Failed to perform migration at index" + i);
            }
        }

        if (currentRevision != migrations.length) {
            // Update the revision in the database if any migrations were performed
            try (var updateRevisionStmt =
                    connection.prepareStatement(
                            """
                                INSERT INTO `info_store` (`key`, `value`)
                                VALUES ('database_revision', ?)
                                ON CONFLICT(`key`) DO UPDATE SET `value`=excluded.`value`;
                            """)) {
                updateRevisionStmt.setInt(1, migrations.length);
                updateRevisionStmt.execute();
                CCLog.debug("Updated revision row in database");
            }
        }
    }

    private static int getDatabaseRevision(@NotNull Connection connection) throws SQLException {
        // Ensure the table exists for the first run
        try (var initTableStmt =
                connection.prepareStatement(
                        """
                            CREATE TABLE IF NOT EXISTS `info_store` (
                                `key` TEXT PRIMARY KEY NOT NULL,
                                `value` TEXT NOT NULL
                            ) STRICT;
                        """)) {
            initTableStmt.execute();
        }

        // Query and parse the revision reported by the database
        try (var fetchRevisionStmt =
                connection.prepareStatement(
                        """
                            SELECT `value` FROM `info_store` WHERE `key` LIKE 'database_revision'
                        """)) {
            ResultSet revisionResult = fetchRevisionStmt.executeQuery();
            if (revisionResult.next()) {
                // The table already has a revision number
                var revisionStr = revisionResult.getString("value");
                try {
                    return Integer.parseInt(revisionStr);
                } catch (Exception e) {
                    throw new IllegalStateException(
                            "Table revision " + revisionStr + " couldn't be parsed as an integer!",
                            e);
                }
            } else {
                // The table doesn't have this row yet, perform all the migrations
                return 0;
            }
        }
    }
}
