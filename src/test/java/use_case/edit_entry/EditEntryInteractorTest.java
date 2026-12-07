package use_case.edit_entry;

import entity.Activity;
import entity.TimeEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.support.FakeActivityStore;
import use_case.support.RecordingPresenter;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class EditEntryInteractorTest {
    private static final String USER = "arish";
    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 5, 9, 0);
    private static final LocalDateTime END = START.plusHours(1);

    private FakeActivityStore store;
    private RecordingPresenter presenter;
    private EditEntryInteractor interactor;
    private Activity activity;
    private TimeEntry entry;

    @BeforeEach
    void setUp() {
        store = new FakeActivityStore();
        presenter = new RecordingPresenter();
        interactor = new EditEntryInteractor(store, presenter);

        activity = new Activity("Study");
        entry = new TimeEntry("e1", START, END);
        activity.addTimeEntry(entry);
        store.add(USER, activity);
    }

    private EditEntryRequestData request(String activityId, String entryId,
                                         LocalDateTime newStart, LocalDateTime newEnd) {
        return new EditEntryRequestData(USER, activityId, entryId, newStart, newEnd);
    }

    @Test
    void nullEntryIdFails() {
        interactor.execute(request(activity.getId(), null, START, END));

        assertEquals("Time entry id cannot be blank.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void blankEntryIdFailsBeforeLookingUpTheActivity() {
        interactor.execute(request("missing-activity", "  ", START, END));

        assertEquals("Time entry id cannot be blank.", presenter.onlyFailure());
    }

    @Test
    void unknownActivityFails() {
        interactor.execute(request("missing-activity", "e1", START, END));

        assertEquals("Activity not found.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void unknownEntryFails() {
        interactor.execute(request(activity.getId(), "missing-entry", START, END));

        assertEquals("Time entry not found.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void nullStartTimeFails() {
        interactor.execute(request(activity.getId(), "e1", null, END));

        assertEquals("Start time cannot be null.", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
        assertEquals(START, entry.getStart());
    }

    @Test
    void endBeforeStartFailsAndLeavesEntryUntouched() {
        interactor.execute(request(activity.getId(), "e1", START.plusHours(5), START.plusHours(4)));

        assertEquals("End time cannot be before start time", presenter.onlyFailure());
        assertEquals(0, store.getSaveCount());
        assertEquals(START, entry.getStart());
        assertEquals(END, entry.getEnd());
    }

    @Test
    void validEditUpdatesTheEntryAndSavesTheActivity() {
        LocalDateTime newStart = START.plusHours(2);
        LocalDateTime newEnd = START.plusHours(4);

        interactor.execute(request(activity.getId(), "e1", newStart, newEnd));

        assertEquals("e1", presenter.onlySuccess(EditEntryUserData.class).getEntryId());
        assertEquals(newStart, entry.getStart());
        assertEquals(newEnd, entry.getEnd());
        assertEquals(1, store.getSaveCount());
    }

    @Test
    void requestDataExposesAllFields() {
        EditEntryRequestData request = new EditEntryRequestData("arish", "a1", "e1", START, END);

        assertEquals("arish", request.getUsername());
        assertEquals("a1", request.getActivityId());
        assertEquals("e1", request.getEntryId());
        assertEquals(START, request.getNewStart());
        assertEquals(END, request.getNewEnd());
    }
}
