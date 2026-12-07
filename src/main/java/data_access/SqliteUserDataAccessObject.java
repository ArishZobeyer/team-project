package data_access;

import data_access.SqliteDatabase.DataAccessException;
import entity.User;
import entity.UserFactory;
import use_case.delete_account.DeleteAccountDataAccessInterface;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/*
 * SqliteUserDataAccessObject
 * --------------------------
 * Stores user accounts in the SQLite "users" table. Drop-in replacement for
 * FileUserDataAccessObject: same interfaces, so the Signup, Login and Logout
 * interactors don't change at all. Also supports Delete Account.
 *
 * The logged-in user is kept in memory only, so every launch starts logged out.
 */
public class SqliteUserDataAccessObject implements UserDataAccessObject, DeleteAccountDataAccessInterface {
    private final SqliteDatabase database;
    private final UserFactory userFactory;
    private String currentUsername = null;

    public SqliteUserDataAccessObject(SqliteDatabase database, UserFactory userFactory) {
        this.database = database;
        this.userFactory = userFactory;
    }

    @Override
    public boolean existsByName(String username) {
        return retrieve(username).isPresent();
    }

    @Override
    public void save(User user) {
        // Upsert (insert, or update the password if the user exists). Not "INSERT OR REPLACE":
        // REPLACE deletes the old row first, which would cascade-delete the user's activities.
        String sql = """
                INSERT INTO users (username, password) VALUES (?, ?)
                ON CONFLICT(username) DO UPDATE SET password = excluded.password""";
        try (Connection c = database.connect(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, user.getUsername());
            s.setString(2, user.getPassword());
            s.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save user " + user.getUsername(), e);
        }
    }

    @Override
    public User get(String username) {
        return retrieve(username).orElse(null);
    }

    @Override
    public Optional<User> retrieve(String username) {
        String sql = "SELECT username, password FROM users WHERE username = ?";
        try (Connection c = database.connect(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, username);
            try (ResultSet row = s.executeQuery()) {
                if (row.next()) {
                    return Optional.of(userFactory.create(row.getString("username"), row.getString("password")));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read user " + username, e);
        }
    }

    /** Deletes the user; their activities and time entries are removed by ON DELETE CASCADE. */
    @Override
    public void deleteUser(String username) {
        try (Connection c = database.connect();
             PreparedStatement s = c.prepareStatement("DELETE FROM users WHERE username = ?")) {
            s.setString(1, username);
            s.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete user " + username, e);
        }
        if (username.equals(currentUsername)) {
            currentUsername = null;
        }
    }

    @Override
    public String getCurrentUsername() {
        return currentUsername;
    }

    @Override
    public void setCurrentUsername(String username) {
        this.currentUsername = username;
    }
}
