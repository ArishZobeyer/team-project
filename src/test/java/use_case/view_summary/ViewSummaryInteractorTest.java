package use_case.view_summary;

import entity.Activity;
import entity.TimeEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.support.FakeActivityStore;
import use_case.support.RecordingPresenter;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ViewSummaryInteractorTest {
    private static final String USER = "arish";
    private static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 5, 9, 0);

    private FakeActivityStore store;
    private RecordingPresenter presenter;
    private ViewSummaryInteractor interactor;

    @BeforeEach
    void setUp() {
        store = new FakeActivityStore();
        presenter = new RecordingPresenter();
        interactor = new ViewSummaryInteractor(store, presenter);
    }

    private Activity addActivity(String name, Duration... sessionLengths) {
        Activity activity = new Activity(name);
        int index = 0;
        for (Duration length : sessionLengths) {
            LocalDateTime start = T0.plusDays(index);
            activity.addTimeEntry(new TimeEntry(name + "-" + index, start, start.plus(length)));
            index++;
        }
        store.add(USER, activity);
        return activity;
    }

    @Test
    void userWithNoActivitiesGetsAnEmptySummary() {
        interactor.execute(new ViewSummaryRequestData(USER, SummaryPeriod.DAILY));

        ViewSummaryUserData data = presenter.onlySuccess(ViewSummaryUserData.class);
        assertTrue(data.getTimePerActivity().isEmpty());
    }

    @Test
    void totalsEachActivitiesEntries() {
        addActivity("Study", Duration.ofHours(1), Duration.ofMinutes(30));
        addActivity("Gaming", Duration.ofMinutes(20));

        interactor.execute(new ViewSummaryRequestData(USER, SummaryPeriod.WEEKLY));

        Map<String, Duration> perActivity = presenter.onlySuccess(ViewSummaryUserData.class).getTimePerActivity();
        assertEquals(2, perActivity.size());
        assertEquals(Duration.ofMinutes(90), perActivity.get("Study"));
        assertEquals(Duration.ofMinutes(20), perActivity.get("Gaming"));
    }

    @Test
    void keepsActivitiesInTheOrderTheyWereStored() {
        addActivity("Study", Duration.ofHours(1));
        addActivity("Gaming", Duration.ofHours(5));
        addActivity("Cooking", Duration.ofHours(2));

        interactor.execute(new ViewSummaryRequestData(USER, SummaryPeriod.MONTHLY));

        List<String> names = new ArrayList<>(
                presenter.onlySuccess(ViewSummaryUserData.class).getTimePerActivity().keySet());
        assertEquals(List.of("Study", "Gaming", "Cooking"), names);
    }

    @Test
    void leavesOutActivitiesWithNoTrackedTime() {
        addActivity("Never used");
        addActivity("Zero length", Duration.ZERO);
        addActivity("Study", Duration.ofHours(1));

        interactor.execute(new ViewSummaryRequestData(USER, SummaryPeriod.DAILY));

        Map<String, Duration> perActivity = presenter.onlySuccess(ViewSummaryUserData.class).getTimePerActivity();
        assertEquals(List.of("Study"), new ArrayList<>(perActivity.keySet()));
    }

    @Test
    void countsElapsedTimeOfARunningEntry() {
        Activity activity = new Activity("Study");
        activity.addTimeEntry(new TimeEntry(LocalDateTime.now().minusMinutes(30)));
        store.add(USER, activity);

        interactor.execute(new ViewSummaryRequestData(USER, SummaryPeriod.DAILY));

        Duration total = presenter.onlySuccess(ViewSummaryUserData.class).getTimePerActivity().get("Study");
        assertTrue(total.compareTo(Duration.ofMinutes(30)) >= 0, "should be at least 30 minutes: " + total);
        assertTrue(total.compareTo(Duration.ofHours(1)) < 0, "should be well under an hour: " + total);
    }

    @Test
    void onlyIncludesTheRequestedUsersActivities() {
        addActivity("Mine", Duration.ofHours(1));
        Activity theirs = new Activity("Theirs");
        theirs.addTimeEntry(new TimeEntry("t1", T0, T0.plusHours(1)));
        store.add("someone-else", theirs);

        interactor.execute(new ViewSummaryRequestData(USER, SummaryPeriod.DAILY));

        Map<String, Duration> perActivity = presenter.onlySuccess(ViewSummaryUserData.class).getTimePerActivity();
        assertEquals(List.of("Mine"), new ArrayList<>(perActivity.keySet()));
    }

    @Test
    void passesTheRequestedPeriodThrough() {
        for (SummaryPeriod period : SummaryPeriod.values()) {
            RecordingPresenter periodPresenter = new RecordingPresenter();
            new ViewSummaryInteractor(store, periodPresenter)
                    .execute(new ViewSummaryRequestData(USER, period));

            assertSame(period, periodPresenter.onlySuccess(ViewSummaryUserData.class).getPeriod());
        }
    }

    @Test
    void requestDataExposesUsernameAndPeriod() {
        ViewSummaryRequestData request = new ViewSummaryRequestData("arish", SummaryPeriod.WEEKLY);

        assertEquals("arish", request.getUsername());
        assertSame(SummaryPeriod.WEEKLY, request.getPeriod());
    }

    @Test
    void userDataExposesBothMapsAndThePeriod() {
        Map<String, Duration> perActivity = new LinkedHashMap<>();
        perActivity.put("Study", Duration.ofHours(1));
        Map<String, Duration> perCategory = new LinkedHashMap<>();
        perCategory.put("Studying", Duration.ofHours(1));

        ViewSummaryUserData data = new ViewSummaryUserData(perActivity, perCategory, SummaryPeriod.MONTHLY);

        assertEquals(perActivity, data.getTimePerActivity());
        assertEquals(perCategory, data.getTimePerCategory());
        assertSame(SummaryPeriod.MONTHLY, data.getPeriod());
    }

    @Test
    void summaryPeriodsAreDailyWeeklyAndMonthly() {
        assertEquals(List.of(SummaryPeriod.DAILY, SummaryPeriod.WEEKLY, SummaryPeriod.MONTHLY),
                List.of(SummaryPeriod.values()));
        assertSame(SummaryPeriod.WEEKLY, SummaryPeriod.valueOf("WEEKLY"));
    }
}
