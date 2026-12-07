package use_case.check_time_limit;

import entity.Activity;
import entity.TimeEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.support.FakeActivityStore;
import use_case.support.RecordingPresenter;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class CheckTimeLimitInteractorTest {
    private static final String USER = "arish";
    private static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 5, 9, 0);

    private FakeActivityStore store;
    private RecordingPresenter presenter;
    private CheckTimeLimitInteractor interactor;

    @BeforeEach
    void setUp() {
        store = new FakeActivityStore();
        presenter = new RecordingPresenter();
        interactor = new CheckTimeLimitInteractor(store, presenter);
    }

    /** Stores an activity with the given budget (null = none) and one finished session of the given length. */
    private Activity addActivity(Duration budget, Duration trackedTime) {
        Activity activity = new Activity("Study", budget);
        activity.addTimeEntry(new TimeEntry("e1", T0, T0.plus(trackedTime)));
        store.add(USER, activity);
        return activity;
    }

    @Test
    void failsWhenActivityDoesNotExist() {
        interactor.execute(new CheckTimeLimitRequestData(USER, "missing"));

        assertEquals("Activity not found.", presenter.onlyFailure());
    }

    @Test
    void failsWhenActivityBelongsToAnotherUser() {
        Activity activity = new Activity("Study", Duration.ofHours(1));
        store.add("someone-else", activity);

        interactor.execute(new CheckTimeLimitRequestData(USER, activity.getId()));

        assertEquals("Activity not found.", presenter.onlyFailure());
    }

    @Test
    void withoutABudgetTheActivityIsNotOverAndHasNoRemainingTime() {
        Activity activity = addActivity(null, Duration.ofHours(10));

        interactor.execute(new CheckTimeLimitRequestData(USER, activity.getId()));

        CheckTimeLimitUserData data = presenter.onlySuccess(CheckTimeLimitUserData.class);
        assertEquals("Study", data.getActivityName());
        assertFalse(data.isOverBudget());
        assertNull(data.getTimeRemaining());
    }

    @Test
    void underBudgetReportsRemainingTime() {
        Activity activity = addActivity(Duration.ofHours(2), Duration.ofMinutes(30));

        interactor.execute(new CheckTimeLimitRequestData(USER, activity.getId()));

        CheckTimeLimitUserData data = presenter.onlySuccess(CheckTimeLimitUserData.class);
        assertEquals("Study", data.getActivityName());
        assertFalse(data.isOverBudget());
        assertEquals(Duration.ofMinutes(90), data.getTimeRemaining());
    }

    @Test
    void reachingTheBudgetExactlyCountsAsOver() {
        Activity activity = addActivity(Duration.ofHours(1), Duration.ofHours(1));

        interactor.execute(new CheckTimeLimitRequestData(USER, activity.getId()));

        CheckTimeLimitUserData data = presenter.onlySuccess(CheckTimeLimitUserData.class);
        assertTrue(data.isOverBudget());
        assertEquals(Duration.ZERO, data.getTimeRemaining());
    }

    @Test
    void overBudgetReportsNegativeRemainingTime() {
        Activity activity = addActivity(Duration.ofHours(1), Duration.ofMinutes(90));

        interactor.execute(new CheckTimeLimitRequestData(USER, activity.getId()));

        CheckTimeLimitUserData data = presenter.onlySuccess(CheckTimeLimitUserData.class);
        assertTrue(data.isOverBudget());
        assertEquals(Duration.ofMinutes(-30), data.getTimeRemaining());
    }

    @Test
    void requestDataExposesUsernameAndActivityId() {
        CheckTimeLimitRequestData request = new CheckTimeLimitRequestData("arish", "a1");

        assertEquals("arish", request.getUsername());
        assertEquals("a1", request.getActivityId());
    }
}
