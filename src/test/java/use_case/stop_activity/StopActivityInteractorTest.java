package use_case.stop_activity;

import entity.Activity;
import entity.TimeEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.support.FakeActivityStore;
import use_case.support.RecordingPresenter;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class StopActivityInteractorTest {
    private static final String USER = "arish";
    private static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 5, 9, 0);

    private FakeActivityStore store;
    private RecordingPresenter presenter;
    private StopActivityInteractor interactor;
    private Activity activity;

    @BeforeEach
    void setUp() {
        store = new FakeActivityStore();
        presenter = new RecordingPresenter();
        interactor = new StopActivityInteractor(store, presenter);

        activity = new Activity("Study");
        store.add(USER, activity);
    }

    @Test
    void nullActivityIdFails() {
        interactor.execute(new StopActivityRequestData(USER, null, T0));

        assertEquals("No activity is selected.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void blankActivityIdFails() {
        interactor.execute(new StopActivityRequestData(USER, " ", T0));

        assertEquals("No activity is selected.", presenter.onlyFailure());
    }

    @Test
    void unknownActivityFails() {
        interactor.execute(new StopActivityRequestData(USER, "missing-activity", T0));

        assertEquals("Activity not found.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void failsWhenNothingIsRunning() {
        activity.addTimeEntry(new TimeEntry("e1", T0.minusHours(2), T0.minusHours(1)));

        interactor.execute(new StopActivityRequestData(USER, activity.getId(), T0));

        assertEquals("No running entry to stop.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void stopsTheRunningEntryAtTheGivenTimeAndSaves() {
        TimeEntry running = new TimeEntry("e1", T0, null);
        activity.addTimeEntry(running);
        LocalDateTime stopTime = T0.plusMinutes(45);

        interactor.execute(new StopActivityRequestData(USER, activity.getId(), stopTime));

        assertEquals("Study", presenter.onlySuccess(StopActivityUserData.class).getActivityName());
        assertFalse(running.isRunning());
        assertEquals(stopTime, running.getEnd());
        assertFalse(activity.getRunningEntry().isPresent());
        assertEquals(1, store.getSaveCount());
    }

    @Test
    void requestDataExposesAllFields() {
        StopActivityRequestData request = new StopActivityRequestData("arish", "a1", T0);

        assertEquals("arish", request.getUsername());
        assertEquals("a1", request.getActivityId());
        assertEquals(T0, request.getCurrentTime());
    }

    @Test
    void requestDataDefaultsToTheCurrentTime() {
        LocalDateTime before = LocalDateTime.now();
        StopActivityRequestData request = new StopActivityRequestData("arish", "a1");
        LocalDateTime after = LocalDateTime.now();

        assertFalse(request.getCurrentTime().isBefore(before));
        assertFalse(request.getCurrentTime().isAfter(after));
    }
}
