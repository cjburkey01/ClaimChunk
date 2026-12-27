package com.cjburkey.claimchunk.data.data020;

import com.cjburkey.claimchunk.CCLog;
import com.cjburkey.claimchunk.data.data020.migration.MigrationHandler;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * This class allows static access to the SQLite database connection, ensuring it doesn't somehow
 * close (Google says it shouldn't), and performing necessary migrations for our data upon
 * initialization.
 *
 * @since 0.2.0
 */
public class DBConnection {

    private final String connectionUrl;
    private Connection dbConnection = null;

    /**
     * Initializes the database at the provided file, performing any migrations necessary to get up
     * to date according to the private MigrationHandler.migrations list.
     *
     * @param dbFile The SQLite database file
     * @throws SQLException Any error that occurs during migrations
     */
    public DBConnection(@NotNull File dbFile) throws SQLException {
        connectionUrl = "jdbc:sqlite:" + dbFile;
        MigrationHandler.performNecessaryMigrations(getConnection());
    }

    /** Closes the connection, if still open. */
    public void close() {
        try {
            if (dbConnection != null && !dbConnection.isClosed()) {
                dbConnection.close();
            }
        } catch (Exception e) {
            CCLog.error("Failed to close SQLite database connection! %s", e.getMessage());
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
        }
    }

    /**
     * Retrieve the connection to the SQLite database.
     *
     * @return Reference to the open database connection.
     * @throws SQLException Any database error occurs.
     */
    public @NotNull Connection getConnection() throws SQLException {
        if (dbConnection == null || dbConnection.isClosed()) {
            dbConnection = DriverManager.getConnection(connectionUrl);

            // Google says to do this every new connection
            try (var enableForeignStmt =
                    dbConnection.prepareStatement("PRAGMA foreign_keys = ON;")) {
                enableForeignStmt.execute();
            }
        }
        return dbConnection;
    }

    /**
     * Attempts to retrieve an open SQLite database connection.
     *
     * @return The connection to the database, or {@code null} if any SQL error occurs.
     */
    public @Nullable Connection tryGetConnection() {
        try {
            return getConnection();
        } catch (SQLException e) {
            CCLog.error("Exception getting connection!");
            //noinspection CallToPrintStackTrace
            e.printStackTrace();
        } catch (IllegalArgumentException _) {
        }
        return null;
    }
}
