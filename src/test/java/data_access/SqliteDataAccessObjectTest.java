package data_access;

import entity.Activity;
import entity.ActivityCategory;
import entity.TimeEntry;
import entity.User;
import entity.UserFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SqliteDataAccessObjectTest {
    private static final LocalDateTime NINE = LocalDateTime.of(2026, 11, 28, 9, 0);
    private static final LocalDateTime TEN = LocalDateTime.of(2026, 11, 28, 10, 0);

    @TempDir
    Path dir;

    private String dbPath;
    private SqliteUserDataAccessObject users;
    private SqliteActivityDataAccessObject activities;

    @BeforeEach
    void setUp() {
        dbPath = dir.resolve("test.db").toString();
        SqliteDatabase db = new SqliteDatabase(dbPath);
        users = new SqliteUserDataAccessObject(db, new UserFactory());
        activities = new SqliteActivityDataAccessObject(db);
        users.save(new User("arish", "pw123"));
        users.save(new User("liam", "pw"));
    }

    /** A fresh set of DAOs on the same file, as if the app was restarted. */
    private SqliteActivityDataAccessObject reopenActivities() {
        return new SqliteActivityDataAccessObject(new SqliteDatabase(dbPath));
    }

    // ---------- users ----------

    @Test
    void usersSurviveRestart() {
        SqliteUserDataAccessObject reopened = new SqliteUserDataAccessObject(new SqliteDatabase(dbPath), new UserFactory());
        assertTrue(reopened.existsByName("arish"));
        assertEquals("pw123", reopened.get("arish").getPassword());
        assertNull(reopened.get("ghost"));
        assertFalse(reopened.existsByName("ghost"));
        assertNull(reopened.getCurrentUsername());   // nobody logged in after restart
    }

    @Test
    void savingExistingUserUpdatesPasswordWithoutLosingActivities() {
        activities.save("arish", new Activity("Gaming"));
        users.save(new User("arish", "newpw"));

        assertEquals("newpw", users.get("arish").getPassword());
        assertEquals(1, activities.getActivities("arish").size());
    }

    @Test
    void deleteUserAlsoDeletesTheirActivitiesAndEntries() {
        Activity gaming = new Activity("Gaming");
        gaming.addTimeEntry(new TimeEntry("e1", NINE, TEN));
        activities.save("arish", gaming);
        activities.save("liam", new Activity("Gym"));
        users.setCurrentUsername("arish");

        users.deleteUser("arish");

        assertTrue(users.retrieve("arish").isEmpty());
        assertNull(users.getCurrentUsername());
        assertTrue(activities.getActivities("arish").isEmpty());
        assertEquals(1, activities.getActivities("liam").size());   // other users untouched
    }

    @Test
    void deletingSomeoneElseKeepsCurrentUser() {
        users.setCurrentUsername("arish");
        users.deleteUser("liam");
        assertEquals("arish", users.getCurrentUsername());
    }

    // ---------- activities ----------

    @Test
    void activitiesAndEntriesSurviveRestart() {
        Activity gaming = new Activity("Gaming", Duration.ofMinutes(90));
        gaming.addTimeEntry(new TimeEntry("e1", NINE, TEN));      // finished
        gaming.addTimeEntry(new TimeEntry("e2", TEN, null));      // still running
        activities.save("arish", gaming);

        Activity loaded = reopenActivities().getActivity("arish", gaming.getId()).orElseThrow();
        assertEquals("Gaming", loaded.getName());
        assertEquals(Duration.ofMinutes(90), loaded.getTimeBudget().orElseThrow());
        assertEquals(2, loaded.getTimeEntries().size());
        assertEquals(TEN, loaded.getTimeEntry("e1").orElseThrow().getEnd());
        assertTrue(loaded.getTimeEntry("e2").orElseThrow().isRunning());
    }

    @Test
    void savingAgainUpdatesNameBudgetAndEntries() {
        Activity gaming = new Activity("Gaming", Duration.ofMinutes(30));
        gaming.addTimeEntry(new TimeEntry("e1", NINE, TEN));
        activities.save("arish", gaming);

        gaming.setName("Video games");
        gaming.setTimeBudget(null);
        gaming.removeTimeEntry("e1");
        gaming.addTimeEntry(new TimeEntry("e2", TEN, null));
        activities.save("arish", gaming);

        Activity loaded = reopenActivities().getActivity("arish", gaming.getId()).orElseThrow();
        assertEquals("Video games", loaded.getName());
        assertTrue(loaded.getTimeBudget().isEmpty());
        assertEquals(1, loaded.getTimeEntries().size());
        assertTrue(loaded.getTimeEntry("e2").isPresent());
        assertEquals(1, activities.getActivities("arish").size());   // updated, not duplicated
    }

    @Test
    void usersOnlySeeTheirOwnActivities() {
        Activity gaming = new Activity("Gaming");
        activities.save("arish", gaming);
        activities.save("liam", new Activity("Gym"));

        assertEquals(1, activities.getActivities("arish").size());
        assertTrue(activities.getActivity("liam", gaming.getId()).isEmpty());
        assertTrue(activities.existsByName("liam", " gym "));   // case-insensitive, trimmed
        assertFalse(activities.existsByName("arish", "Gym"));
        assertFalse(activities.existsByName("arish", null));
        assertTrue(activities.getActivities("nobody").isEmpty());
    }

    @Test
    void activitiesComeBackInCreationOrder() {
        activities.save("arish", new Activity("A"));
        activities.save("arish", new Activity("B"));
        activities.save("arish", new Activity("C"));
        assertEquals("ABC", activities.getActivities("arish").stream()
                .map(Activity::getName).reduce("", String::concat));
    }

    @Test
    void deleteActivityRemovesItAndOnlyIt() {
        Activity gaming = new Activity("Gaming");
        gaming.addTimeEntry(new TimeEntry("e1", NINE, TEN));
        activities.save("arish", gaming);
        Activity study = new Activity("Study");
        activities.save("arish", study);

        activities.delete("liam", gaming.getId());     // wrong owner: nothing happens
        assertTrue(activities.getActivity("arish", gaming.getId()).isPresent());

        activities.delete("arish", gaming.getId());
        assertTrue(reopenActivities().getActivity("arish", gaming.getId()).isEmpty());
        assertTrue(activities.getActivity("arish", study.getId()).isPresent());
    }

    @Test
    void useCaseNamesWork() {
        Activity gaming = new Activity("Gaming");
        activities.save("arish", gaming);
        assertEquals(gaming, activities.retrieve("arish", gaming.getId()).orElseThrow());
        assertEquals(1, activities.retrieveAll("arish").size());
    }

    // ---------- categories ----------

    @Test
    void categorySurvivesRestartAndUpdates() {
        Activity gaming = new Activity("Gaming");
        gaming.setCategory(ActivityCategory.ENTERTAINMENT);
        activities.save("arish", gaming);
        assertEquals(ActivityCategory.ENTERTAINMENT,
                reopenActivities().getActivity("arish", gaming.getId()).orElseThrow().getCategory());

        gaming.setCategory(ActivityCategory.STUDYING);   // recategorize
        activities.save("arish", gaming);
        assertEquals(ActivityCategory.STUDYING,
                reopenActivities().getActivity("arish", gaming.getId()).orElseThrow().getCategory());
    }

    @Test
    void uncategorizedStaysUncategorized() {
        Activity study = new Activity("Study");   // starts UNCATEGORIZED
        activities.save("arish", study);
        assertEquals(ActivityCategory.UNCATEGORIZED,
                reopenActivities().getActivity("arish", study.getId()).orElseThrow().getCategory());
    }

    @Test
    void oldDatabaseWithoutCategoryColumnIsUpgraded() throws Exception {
        String oldPath = dir.resolve("old.db").toString();
        // Build a database the way the previous version of the app did (no category column).
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + oldPath);
             Statement s = c.createStatement()) {
            s.execute("CREATE TABLE users (username TEXT PRIMARY KEY, password TEXT NOT NULL)");
            s.execute("CREATE TABLE activities (id TEXT PRIMARY KEY, username TEXT NOT NULL, "
                    + "name TEXT NOT NULL, time_budget_seconds INTEGER)");
            s.execute("INSERT INTO users VALUES ('arish', 'pw')");
            s.execute("INSERT INTO activities VALUES ('a1', 'arish', 'Gaming', NULL)");
        }

        SqliteDatabase upgraded = new SqliteDatabase(oldPath);
        SqliteActivityDataAccessObject dao = new SqliteActivityDataAccessObject(upgraded);
        Activity gaming = dao.getActivity("arish", "a1").orElseThrow();
        assertEquals(ActivityCategory.UNCATEGORIZED, gaming.getCategory());

        gaming.setCategory(ActivityCategory.ENTERTAINMENT);
        dao.save("arish", gaming);
        assertEquals(ActivityCategory.ENTERTAINMENT, dao.getActivity("arish", "a1").orElseThrow().getCategory());
        new SqliteDatabase(oldPath);   // opening again doesn't try to add the column twice
    }

    @Test
    void savingForUnknownUserFails() {
        assertThrows(SqliteDatabase.DataAccessException.class,
                () -> activities.save("ghost", new Activity("Gaming")));
    }
}
