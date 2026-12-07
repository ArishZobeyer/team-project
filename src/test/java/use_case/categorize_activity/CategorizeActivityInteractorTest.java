package use_case.categorize_activity;

import entity.Activity;
import entity.ActivityCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.support.FakeActivityStore;
import use_case.support.RecordingPresenter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CategorizeActivityInteractorTest {
    private static final String USER = "arish";

    private FakeActivityStore store;
    private RecordingPresenter presenter;
    private StubCategorizer categorizer;
    private CategorizeActivityInteractor interactor;

    /** Categorizer that answers from a fixed table (null if the name isn't in it) and logs what it was asked. */
    private static class StubCategorizer implements ActivityCategorizer {
        final Map<String, String> answers = new HashMap<>();
        final List<String> asked = new ArrayList<>();

        @Override
        public String categorize(String activityName) {
            asked.add(activityName);
            return answers.get(activityName);
        }
    }

    @BeforeEach
    void setUp() {
        store = new FakeActivityStore();
        presenter = new RecordingPresenter();
        categorizer = new StubCategorizer();
        interactor = new CategorizeActivityInteractor(store, categorizer, presenter);
    }

    private Activity addActivity(String name) {
        Activity activity = new Activity(name);
        store.add(USER, activity);
        return activity;
    }

    // ---------- failure: nobody signed in ----------

    @Test
    void nullRequestFails() {
        interactor.execute(null);

        assertEquals("No user is signed in.", presenter.onlyFailure());
        assertTrue(categorizer.asked.isEmpty());
    }

    @Test
    void nullUsernameFails() {
        interactor.execute(new CategorizeActivityRequestData(null));

        assertEquals("No user is signed in.", presenter.onlyFailure());
    }

    @Test
    void blankUsernameFails() {
        interactor.execute(new CategorizeActivityRequestData("   "));

        assertEquals("No user is signed in.", presenter.onlyFailure());
    }

    // ---------- success ----------

    @Test
    void succeedsWithEmptyListWhenUserHasNoActivities() {
        interactor.execute(new CategorizeActivityRequestData(USER));

        CategorizeActivityUserData data = presenter.onlySuccess(CategorizeActivityUserData.class);
        assertTrue(data.getActivities().isEmpty());
        assertEquals(0, store.getSaveCount());
    }

    @Test
    void categorizesAndSavesEveryUncategorizedActivity() {
        Activity notes = addActivity("Taking notes");
        Activity run = addActivity("Morning run");
        categorizer.answers.put("Taking notes", "Studying");
        categorizer.answers.put("Morning run", "exercise.");

        interactor.execute(new CategorizeActivityRequestData(USER));

        assertEquals(ActivityCategory.STUDYING, notes.getCategory());
        assertEquals(ActivityCategory.EXERCISE, run.getCategory());
        assertEquals(2, store.getSaveCount());
        assertEquals(List.of("Taking notes", "Morning run"), categorizer.asked);

        CategorizeActivityUserData data = presenter.onlySuccess(CategorizeActivityUserData.class);
        assertEquals(List.of(notes, run), data.getActivities());
    }

    @Test
    void skipsActivitiesThatAlreadyHaveACategory() {
        Activity dinner = new Activity("a1", "Dinner", null, ActivityCategory.EATING);
        store.add(USER, dinner);

        interactor.execute(new CategorizeActivityRequestData(USER));

        assertTrue(categorizer.asked.isEmpty());
        assertEquals(0, store.getSaveCount());
        assertEquals(ActivityCategory.EATING, dinner.getCategory());
        assertEquals(1, presenter.onlySuccess(CategorizeActivityUserData.class).getActivities().size());
    }

    @Test
    void leavesActivityUncategorizedWhenCategorizerGivesNoUsableAnswer() {
        Activity noAnswer = addActivity("No answer");
        Activity blankAnswer = addActivity("Blank answer");
        categorizer.answers.put("Blank answer", "   ");

        interactor.execute(new CategorizeActivityRequestData(USER));

        assertEquals(ActivityCategory.UNCATEGORIZED, noAnswer.getCategory());
        assertEquals(ActivityCategory.UNCATEGORIZED, blankAnswer.getCategory());
        assertEquals(0, store.getSaveCount());
        presenter.onlySuccess(CategorizeActivityUserData.class);
    }

    @Test
    void savesUnknownLabelAsOther() {
        Activity garden = addActivity("Weeding");
        categorizer.answers.put("Weeding", "Gardening");

        interactor.execute(new CategorizeActivityRequestData(USER));

        assertEquals(ActivityCategory.OTHER, garden.getCategory());
        assertEquals(1, store.getSaveCount());
    }

    @Test
    void onlyLooksAtTheRequestedUsersActivities() {
        addActivity("Mine");
        store.add("someone-else", new Activity("Theirs"));

        interactor.execute(new CategorizeActivityRequestData(USER));

        assertEquals(List.of("Mine"), categorizer.asked);
    }

    // ---------- data classes ----------

    @Test
    void requestDataExposesUsername() {
        assertEquals("arish", new CategorizeActivityRequestData("arish").getUsername());
    }

    @Test
    void userDataExposesActivitiesAsReadOnlyList() {
        Activity activity = new Activity("Study");
        CategorizeActivityUserData data = new CategorizeActivityUserData(List.of(activity));

        assertEquals(List.of(activity), data.getActivities());
        assertThrows(UnsupportedOperationException.class, () -> data.getActivities().add(new Activity("Other")));
    }
}
