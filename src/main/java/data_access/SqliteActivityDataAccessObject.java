package data_access;

import data_access.SqliteDatabase.DataAccessException;
import entity.Activity;
import entity.ActivityCategory;
import entity.TimeEntry;
import use_case.categorize_activity.CategorizeActivityDataAccessInterface;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/*
 * SqliteActivityDataAccessObject
 * ------------------------------
 * Stores activities and their time entries in SQLite. Drop-in replacement for
 * FileActivityDataAccessObject and InMemoryActivityDataAccessObject: it implements
 * the same ActivityDataAccessObject interface, so the dashboard and every
 * activity use case work with it unchanged.
 *
 * Every query filters by username, so each account only ever sees its own activities.
 *
 * save() writes the whole activity in one transaction: it upserts the activity
 * row, then replaces its time entries. Either everything is saved or nothing is.
 */
public class SqliteActivityDataAccessObject
        implements ActivityDataAccessObject, CategorizeActivityDataAccessInterface {
    private final SqliteDatabase database;

    public SqliteActivityDataAccessObject(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public Optional<Activity> getActivity(String username, String activityId) {
        String sql = "SELECT id, name, time_budget_seconds, category FROM activities WHERE username = ? AND id = ?";
        try (Connection c = database.connect(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, username);
            s.setString(2, activityId);
            try (ResultSet row = s.executeQuery()) {
                return row.next() ? Optional.of(readActivity(c, row)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read activity " + activityId, e);
        }
    }

    @Override
    public List<Activity> getActivities(String username) {
        String sql = "SELECT id, name, time_budget_seconds, category FROM activities WHERE username = ? ORDER BY rowid";
        List<Activity> activities = new ArrayList<>();
        try (Connection c = database.connect(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, username);
            try (ResultSet row = s.executeQuery()) {
                while (row.next()) {
                    activities.add(readActivity(c, row));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read activities for " + username, e);
        }
        return activities;
    }

    @Override
    public boolean existsByName(String username, String activityName) {
        if (activityName == null) {
            return false;
        }
        String sql = "SELECT 1 FROM activities WHERE username = ? AND LOWER(name) = LOWER(?)";
        try (Connection c = database.connect(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, username);
            s.setString(2, activityName.trim());
            try (ResultSet row = s.executeQuery()) {
                return row.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not check activity name " + activityName, e);
        }
    }

    @Override
    public void save(String username, Activity activity) {
        String upsertActivity = """
                INSERT INTO activities (id, username, name, time_budget_seconds, category) VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET name = excluded.name,
                                              time_budget_seconds = excluded.time_budget_seconds,
                                              category = excluded.category""";
        String deleteEntries = "DELETE FROM time_entries WHERE activity_id = ?";
        String insertEntry = "INSERT INTO time_entries (id, activity_id, start_time, end_time) VALUES (?, ?, ?, ?)";

        try (Connection c = database.connect()) {
            c.setAutoCommit(false);   // start a transaction
            try (PreparedStatement a = c.prepareStatement(upsertActivity);
                 PreparedStatement d = c.prepareStatement(deleteEntries);
                 PreparedStatement e = c.prepareStatement(insertEntry)) {

                a.setString(1, activity.getId());
                a.setString(2, username);
                a.setString(3, activity.getName());
                Optional<Duration> budget = activity.getTimeBudget();
                if (budget.isPresent()) {
                    a.setLong(4, budget.get().getSeconds());
                } else {
                    a.setNull(4, Types.INTEGER);
                }
                // Store "no category" as NULL. Writing the word "Uncategorized" would come back
                // as OTHER, because ActivityCategory.fromLabel only recognises the default labels.
                ActivityCategory category = activity.getCategory();
                if (ActivityCategory.UNCATEGORIZED.equals(category)) {
                    a.setNull(5, Types.VARCHAR);
                } else {
                    a.setString(5, category.getName());
                }
                a.executeUpdate();

                d.setString(1, activity.getId());
                d.executeUpdate();

                for (TimeEntry entry : activity.getTimeEntries()) {
                    e.setString(1, entry.getId());
                    e.setString(2, activity.getId());
                    e.setString(3, entry.getStart().toString());
                    e.setString(4, entry.getEnd() == null ? null : entry.getEnd().toString());
                    e.addBatch();
                }
                e.executeBatch();
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not save activity " + activity.getName(), ex);
        }
    }

    @Override
    public void delete(String username, String activityId) {
        // Its time entries are removed by ON DELETE CASCADE.
        String sql = "DELETE FROM activities WHERE username = ? AND id = ?";
        try (Connection c = database.connect(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, username);
            s.setString(2, activityId);
            s.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete activity " + activityId, e);
        }
    }

    // Builds an Activity from the current row, then loads its time entries.
    private static Activity readActivity(Connection c, ResultSet row) throws SQLException {
        long seconds = row.getLong("time_budget_seconds");
        Duration budget = row.wasNull() ? null : Duration.ofSeconds(seconds);
        // fromLabel turns a missing/unknown label (e.g. rows saved before categories existed)
        // into UNCATEGORIZED, the same way FileActivityDataAccessObject does.
        ActivityCategory category = ActivityCategory.fromLabel(row.getString("category"));
        Activity activity = new Activity(row.getString("id"), row.getString("name"), budget, category);

        String sql = "SELECT id, start_time, end_time FROM time_entries WHERE activity_id = ? ORDER BY rowid";
        try (PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1, activity.getId());
            try (ResultSet e = s.executeQuery()) {
                while (e.next()) {
                    String end = e.getString("end_time");
                    activity.addTimeEntry(new TimeEntry(
                            e.getString("id"),
                            LocalDateTime.parse(e.getString("start_time")),
                            end == null ? null : LocalDateTime.parse(end)));
                }
            }
        }
        return activity;
    }
}
