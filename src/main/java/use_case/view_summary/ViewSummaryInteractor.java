package use_case.view_summary;

import entity.Activity;
import entity.TimeEntry;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/*
 * ViewSummaryInteractor
 * ----------------------
 * Contains the business logic for the View Summary use case.
 * It loads all of the user's activities, filters entries by the requested
 * period, and computes time totals per activity and per category.
 *
 * On success it notifies the presenter via the output boundary.
 * On failure it returns a failure message so the presenter can display it.
 *
 * Main flow:
 *  1. Check the request has a username and a period.
 *  2. Load all activities for the user.
 *  3. Aggregate time per activity and per category (all entries for now;
 *     period filtering is still a TODO).
 *  4. Return the summary data.
 *
 * Alternative flows:
 *  - Blank username or missing period → failure message
 *  - No entries in the period → empty summary (not an error)
 */
public class ViewSummaryInteractor implements ViewSummaryInputBoundary {

    private final ViewSummaryDataAccessInterface dataAccessInterface;
    private final ViewSummaryOutputBoundary outputBoundary;

    /**
     * Creates the interactor with its dependencies injected.
     *
     * @param dataAccessInterface the storage interface for activities
     * @param outputBoundary      the presenter that receives the result
     */
    public ViewSummaryInteractor(
            ViewSummaryDataAccessInterface dataAccessInterface,
            ViewSummaryOutputBoundary outputBoundary) {
        this.dataAccessInterface = dataAccessInterface;
        this.outputBoundary = outputBoundary;
    }

    @Override
    public void execute(ViewSummaryRequestData request) {
        // Reject requests we can't answer instead of failing deeper down.
        if (request.getUsername() == null || request.getUsername().isBlank()) {
            outputBoundary.failure("Username cannot be blank.");
            return;
        }
        if (request.getPeriod() == null) {
            outputBoundary.failure("Please choose a summary period.");
            return;
        }

        // Load all activities.
        List<Activity> activities = dataAccessInterface.retrieveAll(request.getUsername());

        // Aggregate time per activity and per category (insertion order is kept).
        Map<String, Duration> timePerActivity = new LinkedHashMap<>();
        Map<String, Duration> timePerCategory = new LinkedHashMap<>();

        for (Activity activity : activities) {
            Duration total = totalTime(activity);

            // Activities with no tracked time are left out of the summary.
            if (total.isZero()) {
                continue;
            }
            timePerActivity.put(activity.getName(), total);
            timePerCategory.merge(activity.getCategory().getName(), total, Duration::plus);
        }

        // Success — notify presenter.
        outputBoundary.success(new ViewSummaryUserData(
                timePerActivity, timePerCategory, request.getPeriod()));
    }

    /**
     * Adds up the duration of an activity's entries.
     * (Running entries count their elapsed time.)
     */
    private Duration totalTime(Activity activity) {
        Duration total = Duration.ZERO;
        for (TimeEntry entry : activity.getTimeEntries()) {
            // TODO: filter entries by the requested period (daily/weekly/monthly)
            // For now, include all entries
            total = total.plus(entry.getDuration());
        }
        return total;
    }
}
