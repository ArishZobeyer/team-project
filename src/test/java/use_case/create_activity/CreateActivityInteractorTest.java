package use_case.create_activity;

import entity.Activity;
import entity.ActivityCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.support.FakeActivityStore;
import use_case.support.RecordingPresenter;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CreateActivityInteractorTest {
    private static final String USER = "arish";

    private FakeActivityStore store;

    @BeforeEach
    void setUp() {
        store = new FakeActivityStore();
    }

    /** Runs the use case with a fresh presenter and returns it. */
    private RecordingPresenter run(String username, String activityName) {
        RecordingPresenter presenter = new RecordingPresenter();
        new CreateActivityInteractor(store, presenter)
                .execute(new CreateActivityRequestData(username, activityName));
        return presenter;
    }

    @Test
    void blankNamesAreRejected() {
        assertEquals("Activity name cannot be blank.", run(USER, null).onlyFailure());
        assertEquals("Activity name cannot be blank.", run(USER, "").onlyFailure());
        assertEquals("Activity name cannot be blank.", run(USER, "   ").onlyFailure());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void duplicateNameIsRejected() {
        store.add(USER, new Activity("Study"));

        assertEquals("An activity with this name already exists.", run(USER, "Study").onlyFailure());

        assertEquals(0, store.getSaveCount());
        assertEquals(1, store.getActivities(USER).size());
    }

    @Test
    void validNameIsSavedForTheUser() {
        RecordingPresenter presenter = run(USER, "Study");

        assertEquals("Study", presenter.onlySuccess(CreateActivityUserData.class).getActivityName());
        assertEquals(1, store.getSaveCount());

        List<Activity> saved = store.getActivities(USER);
        assertEquals(1, saved.size());
        assertEquals("Study", saved.get(0).getName());
        assertEquals(Optional.empty(), saved.get(0).getTimeBudget());
        assertEquals(ActivityCategory.UNCATEGORIZED, saved.get(0).getCategory());
        assertTrue(saved.get(0).getTimeEntries().isEmpty());
    }

    @Test
    void nameIsTrimmedBeforeSavingAndReporting() {
        RecordingPresenter presenter = run(USER, "  Study  ");

        assertEquals("Study", presenter.onlySuccess(CreateActivityUserData.class).getActivityName());
        assertEquals("Study", store.getActivities(USER).get(0).getName());
    }

    @Test
    void sameNameIsAllowedForADifferentUser() {
        store.add("someone-else", new Activity("Study"));

        run(USER, "Study").onlySuccess(CreateActivityUserData.class);

        assertEquals(1, store.getActivities(USER).size());
    }

    @Test
    void requestDataExposesUsernameAndActivityName() {
        CreateActivityRequestData request = new CreateActivityRequestData("arish", "Study");

        assertEquals("arish", request.getUsername());
        assertEquals("Study", request.getActivityName());
    }
}
