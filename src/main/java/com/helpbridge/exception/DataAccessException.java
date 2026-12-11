package com.helpbridge.exception;

import java.sql.SQLException;

/**
 * Wraps a SQLException with a message a user can understand.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    /** Translates common database errors into friendly messages. */
    public static DataAccessException from(SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        String raw = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
        String message;
        if (state.startsWith("08") || raw.contains("communications link failure") || raw.contains("connection refused")) {
            message = "Cannot connect to the database.\n\nMake sure Docker Desktop is running and the database is started:\n    docker compose up -d";
        } else if (raw.contains("access denied")) {
            message = "The database rejected the username or password in db.properties.";
        } else if (state.startsWith("23") && raw.contains("duplicate")) {
            message = "That value already exists. Usernames, asset tags and department names must be unique.";
        } else if (state.startsWith("23")) {
            message = "This record is linked to other data (for example, work requests), so it cannot be deleted.\n"
                    + "Tip: deactivate it instead.";
        } else {
            message = "A database error occurred: " + e.getMessage();
        }
        return new DataAccessException(message, e);
    }
}
