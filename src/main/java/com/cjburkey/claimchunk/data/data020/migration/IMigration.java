package com.cjburkey.claimchunk.data.data020.migration;

import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * @since 0.2.0
 */
@FunctionalInterface
public interface IMigration {

    /**
     * @param connection Connection to the SQLite database file.
     * @return {@code true} on success, or {@code false} if a failure occurs. It would be wise to
     *     print info out to the console if returning {@code false}.
     * @throws SQLException Any unhandled errors with queries.
     */
    boolean perform(@NotNull Connection connection) throws SQLException;
}
