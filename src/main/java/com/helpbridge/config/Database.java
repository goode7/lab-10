package com.helpbridge.config;

import com.helpbridge.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Singleton that knows how to open JDBC connections to MySQL.
 * Settings come from db.properties (classpath or working folder) and can be
 * overridden with the HB_DB_URL, HB_DB_USER and HB_DB_PASSWORD environment variables.
 */
public final class Database {

    /** A unit of work that needs a connection. */
    @FunctionalInterface
    public interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }

    private static Database instance;

    private final String url;
    private final String user;
    private final String password;

    private Database() {
        Properties props = new Properties();
        try (InputStream in = Database.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
            // fall back to defaults below
        }
        Path local = Path.of("db.properties");
        if (Files.exists(local)) {
            try (InputStream in = Files.newInputStream(local)) {
                props.load(in);
            } catch (IOException ignored) {
                // keep classpath values
            }
        }
        url = pick("HB_DB_URL", props.getProperty("db.url",
                "jdbc:mysql://localhost:3307/helpbridge?allowPublicKeyRetrieval=true&useSSL=false"));
        user = pick("HB_DB_USER", props.getProperty("db.user", "helpbridge"));
        password = pick("HB_DB_PASSWORD", props.getProperty("db.password", "helpbridge123"));
    }

    private static String pick(String env, String fallback) {
        String value = System.getenv(env);
        return value == null || value.isBlank() ? fallback : value;
    }

    public static synchronized Database get() {
        if (instance == null) {
            instance = new Database();
        }
        return instance;
    }

    public Connection connect() throws SQLException {
        DriverManager.setLoginTimeout(5);
        return DriverManager.getConnection(url, user, password);
    }

    /** Runs read-only or single-statement work with its own connection. */
    public static <T> T query(SqlWork<T> work) {
        try (Connection c = get().connect()) {
            return work.run(c);
        } catch (SQLException e) {
            throw DataAccessException.from(e);
        }
    }

    /** Runs several statements as one transaction: all succeed, or none are saved. */
    public static <T> T inTransaction(SqlWork<T> work) {
        try (Connection c = get().connect()) {
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw DataAccessException.from(e);
        }
    }

    /** Quick check used by the login screen. */
    public static void ping() {
        query(c -> c.isValid(3));
    }
}
