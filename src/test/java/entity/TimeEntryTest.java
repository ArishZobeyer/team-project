package entity;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TimeEntryTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 5, 9, 0);
    private static final LocalDateTime END = START.plusHours(1);

    // ---------- construction ----------

    @Test
    void newEntryIsRunningWithGeneratedId() {
        TimeEntry entry = new TimeEntry(START);

        assertEquals(START, entry.getStart());
        assertNull(entry.getEnd());
        assertTrue(entry.isRunning());
        assertNotNull(entry.getId());
        assertFalse(entry.getId().isBlank());
    }

    @Test
    void newEntriesGetDifferentIds() {
        assertFalse(new TimeEntry(START).getId().equals(new TimeEntry(START).getId()));
    }

    @Test
    void rebuiltEntryKeepsIdStartAndEnd() {
        TimeEntry entry = new TimeEntry("e1", START, END);

        assertEquals("e1", entry.getId());
        assertEquals(START, entry.getStart());
        assertEquals(END, entry.getEnd());
        assertFalse(entry.isRunning());
    }

    @Test
    void rebuiltEntryWithoutEndIsRunning() {
        TimeEntry entry = new TimeEntry("e1", START, null);

        assertTrue(entry.isRunning());
        assertNull(entry.getEnd());
    }

    @Test
    void entryMayEndExactlyWhenItStarts() {
        TimeEntry entry = new TimeEntry("e1", START, START);

        assertFalse(entry.isRunning());
        assertEquals(Duration.ZERO, entry.getDuration());
    }

    @Test
    void constructorRejectsNullId() {
        assertThrows(NullPointerException.class, () -> new TimeEntry(null, START, END));
    }

    @Test
    void constructorRejectsNullStart() {
        assertThrows(NullPointerException.class, () -> new TimeEntry("e1", null, END));
        assertThrows(NullPointerException.class, () -> new TimeEntry((LocalDateTime) null));
    }

    @Test
    void constructorRejectsEndBeforeStart() {
        assertThrows(IllegalArgumentException.class,
                () -> new TimeEntry("e1", START, START.minusSeconds(1)));
    }

    // ---------- stop ----------

    @Test
    void stopSetsEndAndEndsRunning() {
        TimeEntry entry = new TimeEntry("e1", START, null);

        entry.stop(END);

        assertEquals(END, entry.getEnd());
        assertFalse(entry.isRunning());
    }

    @Test
    void stopRejectsAnEntryThatIsAlreadyStopped() {
        TimeEntry entry = new TimeEntry("e1", START, END);

        assertThrows(IllegalStateException.class, () -> entry.stop(END.plusHours(1)));
        assertEquals(END, entry.getEnd());
    }

    @Test
    void stopRejectsNullTime() {
        TimeEntry entry = new TimeEntry("e1", START, null);

        assertThrows(NullPointerException.class, () -> entry.stop(null));
        assertTrue(entry.isRunning());
    }

    @Test
    void stopRejectsTimeBeforeStartAndKeepsEntryRunning() {
        TimeEntry entry = new TimeEntry("e1", START, null);

        assertThrows(IllegalArgumentException.class, () -> entry.stop(START.minusMinutes(1)));
        assertTrue(entry.isRunning());
    }

    // ---------- setTimes ----------

    @Test
    void setTimesUpdatesStartAndEnd() {
        TimeEntry entry = new TimeEntry("e1", START, END);
        LocalDateTime newStart = START.plusHours(2);
        LocalDateTime newEnd = START.plusHours(5);

        entry.setTimes(newStart, newEnd);

        assertEquals(newStart, entry.getStart());
        assertEquals(newEnd, entry.getEnd());
        assertEquals(Duration.ofHours(3), entry.getDuration());
    }

    @Test
    void setTimesRejectsNullStart() {
        TimeEntry entry = new TimeEntry("e1", START, END);

        assertThrows(NullPointerException.class, () -> entry.setTimes(null, END));
        assertEquals(START, entry.getStart());
    }

    @Test
    void setTimesRejectsEndBeforeStartAndChangesNothing() {
        TimeEntry entry = new TimeEntry("e1", START, END);

        assertThrows(IllegalArgumentException.class,
                () -> entry.setTimes(START.plusHours(3), START.plusHours(2)));

        assertEquals(START, entry.getStart());
        assertEquals(END, entry.getEnd());
    }

    // ---------- duration ----------

    @Test
    void durationOfStoppedEntryIsEndMinusStart() {
        assertEquals(Duration.ofMinutes(90),
                new TimeEntry("e1", START, START.plusMinutes(90)).getDuration());
    }

    @Test
    void durationOfRunningEntryIsTimeElapsedSoFar() {
        TimeEntry entry = new TimeEntry(LocalDateTime.now().minusHours(1));

        Duration elapsed = entry.getDuration();

        assertTrue(elapsed.compareTo(Duration.ofHours(1)) >= 0, "should be at least an hour: " + elapsed);
        assertTrue(elapsed.compareTo(Duration.ofHours(2)) < 0, "should be well under two hours: " + elapsed);
    }

    // ---------- equality ----------

    @Test
    void entryEqualsItself() {
        TimeEntry entry = new TimeEntry("e1", START, END);

        assertTrue(entry.equals(entry));
    }

    @Test
    void entryIsNotEqualToNullOrOtherTypes() {
        TimeEntry entry = new TimeEntry("e1", START, END);

        assertFalse(entry.equals(null));
        assertFalse(entry.equals("e1"));
    }

    @Test
    void entriesWithSameIdAreEqualEvenIfTimesDiffer() {
        TimeEntry first = new TimeEntry("e1", START, END);
        TimeEntry second = new TimeEntry("e1", START.plusDays(1), null);

        assertTrue(first.equals(second));
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void entriesWithDifferentIdsAreNotEqual() {
        assertFalse(new TimeEntry("e1", START, END).equals(new TimeEntry("e2", START, END)));
    }
}
