package entity;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ActivityTest {
    private static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 5, 9, 0);

    /** A finished session starting at T0 and lasting the given time. */
    private static TimeEntry stopped(String id, Duration length) {
        return new TimeEntry(id, T0, T0.plus(length));
    }

    /** A session that is still running. */
    private static TimeEntry running(String id) {
        return new TimeEntry(id, T0, null);
    }

    // ---------- construction ----------

    @Test
    void nameOnlyConstructorUsesDefaults() {
        Activity activity = new Activity("Study");

        assertNotNull(activity.getId());
        assertFalse(activity.getId().isBlank());
        assertEquals("Study", activity.getName());
        assertEquals(Optional.empty(), activity.getTimeBudget());
        assertEquals(ActivityCategory.UNCATEGORIZED, activity.getCategory());
        assertTrue(activity.getTimeEntries().isEmpty());
    }

    @Test
    void newActivitiesGetDifferentIds() {
        assertFalse(new Activity("Study").getId().equals(new Activity("Study").getId()));
    }

    @Test
    void nameAndBudgetConstructorStoresBudget() {
        Activity activity = new Activity("Gaming", Duration.ofHours(2));

        assertEquals("Gaming", activity.getName());
        assertEquals(Optional.of(Duration.ofHours(2)), activity.getTimeBudget());
        assertEquals(ActivityCategory.UNCATEGORIZED, activity.getCategory());
    }

    @Test
    void idConstructorKeepsIdAndHasNoCategoryYet() {
        Activity activity = new Activity("a1", "Study", Duration.ofMinutes(30));

        assertEquals("a1", activity.getId());
        assertEquals("Study", activity.getName());
        assertEquals(Optional.of(Duration.ofMinutes(30)), activity.getTimeBudget());
        assertEquals(ActivityCategory.UNCATEGORIZED, activity.getCategory());
    }

    @Test
    void fullConstructorKeepsCategory() {
        Activity activity = new Activity("a1", "Study", null, ActivityCategory.STUDYING);

        assertEquals(ActivityCategory.STUDYING, activity.getCategory());
        assertEquals(Optional.empty(), activity.getTimeBudget());
    }

    @Test
    void constructorTrimsName() {
        assertEquals("Study", new Activity("  Study  ").getName());
    }

    @Test
    void constructorRejectsNullId() {
        assertThrows(NullPointerException.class, () -> new Activity(null, "Study", null));
    }

    @Test
    void constructorRejectsNullAndBlankNames() {
        assertThrows(IllegalArgumentException.class, () -> new Activity((String) null));
        assertThrows(IllegalArgumentException.class, () -> new Activity(""));
        assertThrows(IllegalArgumentException.class, () -> new Activity("   "));
    }

    @Test
    void constructorRejectsZeroAndNegativeBudgets() {
        assertThrows(IllegalArgumentException.class, () -> new Activity("Study", Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new Activity("Study", Duration.ofMinutes(-5)));
    }

    // ---------- setters ----------

    @Test
    void setNameChangesAndTrimsName() {
        Activity activity = new Activity("Study");

        activity.setName("  Homework ");

        assertEquals("Homework", activity.getName());
    }

    @Test
    void setNameRejectsNullAndBlankAndKeepsOldName() {
        Activity activity = new Activity("Study");

        assertThrows(IllegalArgumentException.class, () -> activity.setName(null));
        assertThrows(IllegalArgumentException.class, () -> activity.setName("  "));

        assertEquals("Study", activity.getName());
    }

    @Test
    void setTimeBudgetChangesAndRemovesBudget() {
        Activity activity = new Activity("Study");

        activity.setTimeBudget(Duration.ofHours(1));
        assertEquals(Optional.of(Duration.ofHours(1)), activity.getTimeBudget());

        activity.setTimeBudget(null);
        assertEquals(Optional.empty(), activity.getTimeBudget());
    }

    @Test
    void setTimeBudgetRejectsZeroAndNegativeAndKeepsOldBudget() {
        Activity activity = new Activity("Study", Duration.ofHours(1));

        assertThrows(IllegalArgumentException.class, () -> activity.setTimeBudget(Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> activity.setTimeBudget(Duration.ofSeconds(-1)));

        assertEquals(Optional.of(Duration.ofHours(1)), activity.getTimeBudget());
    }

    @Test
    void setCategoryChangesCategory() {
        Activity activity = new Activity("Study");

        activity.setCategory(ActivityCategory.STUDYING);

        assertEquals(ActivityCategory.STUDYING, activity.getCategory());
    }

    @Test
    void setCategoryNullFallsBackToUncategorized() {
        Activity activity = new Activity("a1", "Study", null, ActivityCategory.STUDYING);

        activity.setCategory(null);

        assertEquals(ActivityCategory.UNCATEGORIZED, activity.getCategory());
    }

    // ---------- time entries ----------

    @Test
    void entriesComeBackInTheOrderTheyWereAdded() {
        Activity activity = new Activity("Study");
        TimeEntry first = stopped("e1", Duration.ofHours(1));
        TimeEntry second = stopped("e2", Duration.ofHours(2));
        TimeEntry third = running("e3");

        activity.addTimeEntry(first);
        activity.addTimeEntry(second);
        activity.addTimeEntry(third);

        assertEquals(List.of(first, second, third), activity.getTimeEntries());
    }

    @Test
    void getTimeEntriesIsReadOnly() {
        Activity activity = new Activity("Study");

        assertThrows(UnsupportedOperationException.class,
                () -> activity.getTimeEntries().add(stopped("e1", Duration.ofHours(1))));
    }

    @Test
    void getTimeEntriesIsASnapshot() {
        Activity activity = new Activity("Study");
        List<TimeEntry> before = activity.getTimeEntries();

        activity.addTimeEntry(stopped("e1", Duration.ofHours(1)));

        assertTrue(before.isEmpty());
        assertEquals(1, activity.getTimeEntries().size());
    }

    @Test
    void addTimeEntryRejectsNull() {
        Activity activity = new Activity("Study");

        assertThrows(NullPointerException.class, () -> activity.addTimeEntry(null));
    }

    @Test
    void addTimeEntryAllowsOneRunningEntry() {
        Activity activity = new Activity("Study");
        TimeEntry entry = running("e1");

        activity.addTimeEntry(entry);

        assertEquals(Optional.of(entry), activity.getRunningEntry());
    }

    @Test
    void addTimeEntryRejectsASecondRunningEntry() {
        Activity activity = new Activity("Study");
        activity.addTimeEntry(running("e1"));

        assertThrows(IllegalStateException.class, () -> activity.addTimeEntry(running("e2")));

        assertEquals(1, activity.getTimeEntries().size());
    }

    @Test
    void addTimeEntryAllowsAStoppedEntryWhileAnotherIsRunning() {
        Activity activity = new Activity("Study");
        activity.addTimeEntry(running("e1"));

        activity.addTimeEntry(stopped("e2", Duration.ofHours(1)));

        assertEquals(2, activity.getTimeEntries().size());
    }

    @Test
    void getTimeEntryFindsEntryById() {
        Activity activity = new Activity("Study");
        TimeEntry entry = stopped("e1", Duration.ofHours(1));
        activity.addTimeEntry(entry);

        assertEquals(Optional.of(entry), activity.getTimeEntry("e1"));
    }

    @Test
    void getTimeEntryIsEmptyForUnknownId() {
        Activity activity = new Activity("Study");
        activity.addTimeEntry(stopped("e1", Duration.ofHours(1)));

        assertEquals(Optional.empty(), activity.getTimeEntry("nope"));
    }

    @Test
    void removeTimeEntryRemovesExistingEntry() {
        Activity activity = new Activity("Study");
        activity.addTimeEntry(stopped("e1", Duration.ofHours(1)));

        assertTrue(activity.removeTimeEntry("e1"));

        assertEquals(Optional.empty(), activity.getTimeEntry("e1"));
        assertTrue(activity.getTimeEntries().isEmpty());
    }

    @Test
    void removeTimeEntryReturnsFalseForUnknownId() {
        Activity activity = new Activity("Study");
        activity.addTimeEntry(stopped("e1", Duration.ofHours(1)));

        assertFalse(activity.removeTimeEntry("nope"));

        assertEquals(1, activity.getTimeEntries().size());
    }

    // ---------- running entry ----------

    @Test
    void noRunningEntryWhenThereAreNoEntries() {
        assertEquals(Optional.empty(), new Activity("Study").getRunningEntry());
    }

    @Test
    void noRunningEntryWhenEverySessionIsStopped() {
        Activity activity = new Activity("Study");
        activity.addTimeEntry(stopped("e1", Duration.ofHours(1)));

        assertEquals(Optional.empty(), activity.getRunningEntry());
    }

    @Test
    void runningEntryIsFoundAmongStoppedOnes() {
        Activity activity = new Activity("Study");
        TimeEntry live = running("e2");
        activity.addTimeEntry(stopped("e1", Duration.ofHours(1)));
        activity.addTimeEntry(live);

        assertEquals(Optional.of(live), activity.getRunningEntry());
    }

    @Test
    void runningEntryDisappearsOnceStopped() {
        Activity activity = new Activity("Study");
        TimeEntry live = running("e1");
        activity.addTimeEntry(live);

        live.stop(T0.plusHours(1));

        assertEquals(Optional.empty(), activity.getRunningEntry());
    }

    // ---------- time calculations ----------

    @Test
    void totalTimeIsZeroWithoutEntries() {
        assertEquals(Duration.ZERO, new Activity("Study").getTotalTime());
    }

    @Test
    void totalTimeAddsUpAllEntries() {
        Activity activity = new Activity("Study");
        activity.addTimeEntry(stopped("e1", Duration.ofHours(1)));
        activity.addTimeEntry(stopped("e2", Duration.ofMinutes(30)));

        assertEquals(Duration.ofMinutes(90), activity.getTotalTime());
    }

    @Test
    void totalTimeCountsElapsedTimeOfRunningEntry() {
        Activity activity = new Activity("Study");
        activity.addTimeEntry(new TimeEntry(LocalDateTime.now().minusHours(2)));

        Duration total = activity.getTotalTime();

        assertTrue(total.compareTo(Duration.ofHours(2)) >= 0, "should be at least two hours: " + total);
        assertTrue(total.compareTo(Duration.ofHours(3)) < 0, "should be well under three hours: " + total);
    }

    @Test
    void neverOverBudgetWithoutABudget() {
        Activity activity = new Activity("Study");
        activity.addTimeEntry(stopped("e1", Duration.ofHours(100)));

        assertFalse(activity.isOverBudget());
    }

    @Test
    void notOverBudgetWhileUnderTheBudget() {
        Activity activity = new Activity("Study", Duration.ofHours(2));
        activity.addTimeEntry(stopped("e1", Duration.ofHours(1)));

        assertFalse(activity.isOverBudget());
    }

    @Test
    void notOverBudgetExactlyAtTheBudget() {
        Activity activity = new Activity("Study", Duration.ofHours(1));
        activity.addTimeEntry(stopped("e1", Duration.ofHours(1)));

        assertFalse(activity.isOverBudget());
    }

    @Test
    void overBudgetOncePastTheBudget() {
        Activity activity = new Activity("Study", Duration.ofHours(1));
        activity.addTimeEntry(stopped("e1", Duration.ofMinutes(61)));

        assertTrue(activity.isOverBudget());
    }

    // ---------- equality ----------

    @Test
    void activityEqualsItself() {
        Activity activity = new Activity("Study");

        assertTrue(activity.equals(activity));
    }

    @Test
    void activityIsNotEqualToNullOrOtherTypes() {
        Activity activity = new Activity("a1", "Study", null);

        assertFalse(activity.equals(null));
        assertFalse(activity.equals("a1"));
    }

    @Test
    void activitiesWithSameIdAreEqualEvenIfNameDiffers() {
        Activity original = new Activity("a1", "Study", null);
        Activity renamed = new Activity("a1", "Homework", Duration.ofHours(1));

        assertTrue(original.equals(renamed));
        assertEquals(original.hashCode(), renamed.hashCode());
    }

    @Test
    void activitiesWithDifferentIdsAreNotEqual() {
        assertFalse(new Activity("a1", "Study", null).equals(new Activity("a2", "Study", null)));
    }
}
