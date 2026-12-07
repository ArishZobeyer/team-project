package data_access;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/*
 * SqliteDatabase
 * --------------
 * Owns the connection details for the app's local SQLite database file
 * (e.g. timetracker.db) and creates the tables the first time it runs.
 * Both SqliteUserDataAccessObject and SqliteActivityDataAccessObject share one
 * instance, so users, activities and time entries live in the same database.
 *
 * Tables:
 *   users        (username PK, password)
 *   activities   (id PK, username -> users, name, time_budget_seconds, category)
 *   time_entries (id PK, activity_id -> activities, start_time, end_time)
 *
 * ON DELETE CASCADE means deleting a user also deletes their activities, and
 * deleting an activity also deletes its time entries. That's what Delete
 * Account needs.
 */
public class SqliteDatabase {
    private final String url;

    public SqliteDatabase(String filePath) {
        this.url = "jdbc:sqlite:" + filePath;
        createTables();
    }

    /** Opens a new connection with foreign keys (and so cascading deletes) turned on. */
    public Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            // SQLite ignores foreign keys unless this is set on every connection.
            statement.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    private void createTables() {
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS users (
                        username TEXT PRIMARY KEY,
                        password TEXT NOT NULL
                    )""");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS activities (
                        id                  TEXT PRIMARY KEY,
                        username            TEXT NOT NULL REFERENCES users(username) ON DELETE CASCADE,
                        name                TEXT NOT NULL,
                        time_budget_seconds INTEGER,
                        category            TEXT
                    )""");
            addColumnIfMissing(connection, "activities", "category", "TEXT");
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS time_entries (
                        id          TEXT PRIMARY KEY,
                        activity_id TEXT NOT NULL REFERENCES activities(id) ON DELETE CASCADE,
                        start_time  TEXT NOT NULL,
                        end_time    TEXT
                    )""");
        } catch (SQLException e) {
            throw new DataAccessException("Could not set up database at " + url, e);
        }
    }

    /*
     * Upgrades a database made by an older version of the app. CREATE TABLE IF NOT EXISTS
     * skips tables that already exist, so a column added later (like category) has to be
     * added here, or older timetracker.db files would crash on startup.
     */
    private static void addColumnIfMissing(Connection connection, String table, String column, String type)
            throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet columns = statement.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (columns.next()) {
                if (columns.getString("name").equalsIgnoreCase(column)) {
                    return;
                }
            }
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + type);
        }
    }

    /** Unchecked wrapper for SQL errors, so interfaces don't have to declare SQLException. */
    public static class DataAccessException extends RuntimeException {
        public DataAccessException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
