package use_case.delete_entry;

import entity.Activity;
import entity.TimeEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.support.FakeActivityStore;
import use_case.support.RecordingPresenter;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class DeleteEntryInteractorTest {
    private static final String USER = "arish";
    private static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 5, 9, 0);

    private FakeActivityStore store;
    private RecordingPresenter presenter;
    private DeleteEntryInteractor interactor;
    private Activity activity;

    @BeforeEach
    void setUp() {
        store = new FakeActivityStore();
        presenter = new RecordingPresenter();
        interactor = new DeleteEntryInteractor(store, presenter);

        activity = new Activity("Study");
        activity.addTimeEntry(new TimeEntry("e1", T0, T0.plusHours(1)));
        activity.addTimeEntry(new TimeEntry("e2", T0.plusHours(2), T0.plusHours(3)));
        store.add(USER, activity);
    }

    @Test
    void nullEntryIdFails() {
        interactor.execute(new DeleteEntryRequestData(USER, activity.getId(), null));

        assertEquals("Time entry id cannot be blank.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void blankEntryIdFailsBeforeLookingUpTheActivity() {
        interactor.execute(new DeleteEntryRequestData(USER, "missing-activity", "  "));

        assertEquals("Time entry id cannot be blank.", presenter.onlyFailure());
    }

    @Test
    void unknownActivityFails() {
        interactor.execute(new DeleteEntryRequestData(USER, "missing-activity", "e1"));

        assertEquals("Activity not found.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void unknownEntryFails() {
        interactor.execute(new DeleteEntryRequestData(USER, activity.getId(), "missing-entry"));

        assertEquals("Time entry not found.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
        assertEquals(2, activity.getTimeEntries().size());
    }

    @Test
    void existingEntryIsRemovedAndActivitySaved() {
        interactor.execute(new DeleteEntryRequestData(USER, activity.getId(), "e1"));

        assertEquals("e1", presenter.onlySuccess(DeleteEntryUserData.class).getEntryId());
        assertFalse(activity.getTimeEntry("e1").isPresent());
        assertTrue(activity.getTimeEntry("e2").isPresent());
        assertEquals(1, store.getSaveCount());
    }

    @Test
    void requestDataExposesUsernameActivityIdAndEntryId() {
        DeleteEntryRequestData request = new DeleteEntryRequestData("arish", "a1", "e1");

        assertEquals("arish", request.getUsername());
        assertEquals("a1", request.getActivityId());
        assertEquals("e1", request.getEntryId());
    }
}
