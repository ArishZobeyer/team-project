package use_case.start_activity;

import entity.Activity;
import entity.TimeEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.support.FakeActivityStore;
import use_case.support.RecordingPresenter;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class StartActivityInteractorTest {
    private static final String USER = "arish";
    private static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 5, 9, 0);

    private FakeActivityStore store;
    private RecordingPresenter presenter;
    private StartActivityInteractor interactor;
    private Activity activity;

    @BeforeEach
    void setUp() {
        store = new FakeActivityStore();
        presenter = new RecordingPresenter();
        interactor = new StartActivityInteractor(store, presenter);

        activity = new Activity("Study");
        store.add(USER, activity);
    }

    @Test
    void nullActivityIdFails() {
        interactor.execute(new StartActivityRequestData(USER, null, T0));

        assertEquals("No activity is selected.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void blankActivityIdFails() {
        interactor.execute(new StartActivityRequestData(USER, "  ", T0));

        assertEquals("No activity is selected.", presenter.onlyFailure());
    }

    @Test
    void unknownActivityFails() {
        interactor.execute(new StartActivityRequestData(USER, "missing-activity", T0));

        assertEquals("Activity not found.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void failsWhenTheActivityIsAlreadyRunning() {
        activity.addTimeEntry(new TimeEntry("e1", T0.minusHours(1), null));

        interactor.execute(new StartActivityRequestData(USER, activity.getId(), T0));

        assertEquals("An activity is already running. Stop it first.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
        assertEquals(1, activity.getTimeEntries().size());
    }

    @Test
    void startsARunningEntryAtTheGivenTimeAndSaves() {
        interactor.execute(new StartActivityRequestData(USER, activity.getId(), T0));

        assertEquals("Study", presenter.onlySuccess(StartActivityUserData.class).getActivityName());
        Optional<TimeEntry> running = activity.getRunningEntry();
        assertTrue(running.isPresent());
        assertEquals(T0, running.get().getStart());
        assertEquals(1, store.getSaveCount());
    }

    @Test
    void canStartAgainAfterThePreviousSessionWasStopped() {
        activity.addTimeEntry(new TimeEntry("e1", T0.minusHours(2), T0.minusHours(1)));

        interactor.execute(new StartActivityRequestData(USER, activity.getId(), T0));

        presenter.onlySuccess(StartActivityUserData.class);
        assertEquals(2, activity.getTimeEntries().size());
        assertTrue(activity.getRunningEntry().isPresent());
    }

    @Test
    void requestDataExposesAllFields() {
        StartActivityRequestData request = new StartActivityRequestData("arish", "a1", T0);

        assertEquals("arish", request.getUsername());
        assertEquals("a1", request.getActivityId());
        assertEquals(T0, request.getCurrentTime());
    }

    @Test
    void requestDataDefaultsToTheCurrentTime() {
        LocalDateTime before = LocalDateTime.now();
        StartActivityRequestData request = new StartActivityRequestData("arish", "a1");
        LocalDateTime after = LocalDateTime.now();

        assertFalse(request.getCurrentTime().isBefore(before));
        assertFalse(request.getCurrentTime().isAfter(after));
    }
}
