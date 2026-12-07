package use_case.delete_activity;

import entity.Activity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.support.FakeActivityStore;
import use_case.support.RecordingPresenter;

import static org.junit.jupiter.api.Assertions.*;

class DeleteActivityInteractorTest {
    private static final String USER = "arish";

    private FakeActivityStore store;
    private RecordingPresenter presenter;
    private DeleteActivityInteractor interactor;

    @BeforeEach
    void setUp() {
        store = new FakeActivityStore();
        presenter = new RecordingPresenter();
        interactor = new DeleteActivityInteractor(store, presenter);
    }

    @Test
    void nullActivityIdFails() {
        interactor.execute(new DeleteActivityRequestData(USER, null));

        assertEquals("Activity id cannot be blank.", presenter.onlyFailure());
        assertEquals(0, store.getDeleteCount());
    }

    @Test
    void blankActivityIdFails() {
        interactor.execute(new DeleteActivityRequestData(USER, "  "));

        assertEquals("Activity id cannot be blank.", presenter.onlyFailure());
        assertEquals(0, store.getDeleteCount());
    }

    @Test
    void existingActivityIsDeletedForTheUser() {
        Activity activity = new Activity("Study");
        store.add(USER, activity);

        interactor.execute(new DeleteActivityRequestData(USER, activity.getId()));

        assertEquals(activity.getId(), presenter.onlySuccess(DeleteActivityUserData.class).getActivityId());
        assertEquals(1, store.getDeleteCount());
        assertEquals(USER, store.getLastDeletedUsername());
        assertEquals(activity.getId(), store.getLastDeletedActivityId());
        assertFalse(store.retrieve(USER, activity.getId()).isPresent());
    }

    @Test
    void requestDataExposesUsernameAndActivityId() {
        DeleteActivityRequestData request = new DeleteActivityRequestData("arish", "a1");

        assertEquals("arish", request.getUsername());
        assertEquals("a1", request.getActivityId());
    }
}
