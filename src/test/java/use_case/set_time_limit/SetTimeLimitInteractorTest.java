package use_case.set_time_limit;

import entity.Activity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.support.FakeActivityStore;
import use_case.support.RecordingPresenter;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SetTimeLimitInteractorTest {
    private static final String USER = "arish";

    private FakeActivityStore store;
    private RecordingPresenter presenter;
    private SetTimeLimitInteractor interactor;
    private Activity activity;

    @BeforeEach
    void setUp() {
        store = new FakeActivityStore();
        presenter = new RecordingPresenter();
        interactor = new SetTimeLimitInteractor(store, presenter);

        activity = new Activity("Study", Duration.ofHours(1));
        store.add(USER, activity);
    }

    @Test
    void negativeLimitFailsBeforeLookingUpTheActivity() {
        interactor.execute(new SetTimeLimitRequestData(USER, "missing-activity", Duration.ofMinutes(-1)));

        assertEquals("Time limit must be positive.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void zeroLimitFailsAndKeepsOldLimit() {
        interactor.execute(new SetTimeLimitRequestData(USER, activity.getId(), Duration.ZERO));

        assertEquals("Time limit must be positive.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
        assertEquals(Optional.of(Duration.ofHours(1)), activity.getTimeBudget());
    }

    @Test
    void unknownActivityFails() {
        interactor.execute(new SetTimeLimitRequestData(USER, "missing-activity", Duration.ofHours(2)));

        assertEquals("Activity not found.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void unknownActivityFailsWhenRemovingALimitToo() {
        interactor.execute(new SetTimeLimitRequestData(USER, "missing-activity", null));

        assertEquals("Activity not found.", presenter.onlyFailure());
    }

    @Test
    void positiveLimitIsSetAndSaved() {
        interactor.execute(new SetTimeLimitRequestData(USER, activity.getId(), Duration.ofHours(3)));

        SetTimeLimitUserData data = presenter.onlySuccess(SetTimeLimitUserData.class);
        assertEquals("Study", data.getActivityName());
        assertEquals(Duration.ofHours(3), data.getTimeLimit());
        assertEquals(Optional.of(Duration.ofHours(3)), activity.getTimeBudget());
        assertEquals(1, store.getSaveCount());
    }

    @Test
    void nullLimitRemovesTheExistingLimit() {
        interactor.execute(new SetTimeLimitRequestData(USER, activity.getId(), null));

        SetTimeLimitUserData data = presenter.onlySuccess(SetTimeLimitUserData.class);
        assertNull(data.getTimeLimit());
        assertEquals(Optional.empty(), activity.getTimeBudget());
        assertEquals(1, store.getSaveCount());
    }

    @Test
    void requestDataExposesAllFields() {
        SetTimeLimitRequestData request = new SetTimeLimitRequestData("arish", "a1", Duration.ofMinutes(45));

        assertEquals("arish", request.getUsername());
        assertEquals("a1", request.getActivityId());
        assertEquals(Duration.ofMinutes(45), request.getTimeLimit());
    }
}
