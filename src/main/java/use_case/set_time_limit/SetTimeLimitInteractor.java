package use_case.set_time_limit;

import entity.Activity;
import java.time.Duration;
import java.util.Optional;

/*
 * SetTimeLimitInteractor
 * -----------------------
 * Contains the business logic for the Set Time Limit use case.
 * It loads the activity, sets the time budget, and persists the activity.
 *
 * On success it notifies the presenter via the output boundary.
 * On failure it returns a failure message so the presenter can display it.
 *
 * Main flow:
 *  1. Validate that the time limit is positive (or null to remove).
 *  2. Load the activity.
 *  3. Set the time budget.
 *  4. Save the activity.
 *
 * Alternative flows:
 *  - Activity not found → failure message
 *  - Invalid limit → failure message
 */
public class SetTimeLimitInteractor implements SetTimeLimitInputBoundary {

    private static final String INVALID_LIMIT_MESSAGE = "Time limit must be positive.";
    private static final String ACTIVITY_NOT_FOUND_MESSAGE = "Activity not found.";

    private final SetTimeLimitDataAccessInterface dataAccessInterface;
    private final SetTimeLimitOutputBoundary outputBoundary;

    /**
     * Creates the interactor with its dependencies injected.
     *
     * @param dataAccessInterface the storage interface for activities
     * @param outputBoundary      the presenter that receives the result
     */
    public SetTimeLimitInteractor(
            SetTimeLimitDataAccessInterface dataAccessInterface,
            SetTimeLimitOutputBoundary outputBoundary) {
        this.dataAccessInterface = dataAccessInterface;
        this.outputBoundary = outputBoundary;
    }

    @Override
    public void execute(SetTimeLimitRequestData request) {
        // Validate time limit.
        Duration timeLimit = request.getTimeLimit();
        if (!isValidLimit(timeLimit)) {
            outputBoundary.failure(INVALID_LIMIT_MESSAGE);
            return;
        }

        // Load the activity.
        Optional<Activity> found =
                dataAccessInterface.retrieve(request.getUsername(), request.getActivityId());
        if (found.isEmpty()) {
            outputBoundary.failure(ACTIVITY_NOT_FOUND_MESSAGE);
            return;
        }
        Activity activity = found.get();

        // Set the time budget.
        activity.setTimeBudget(timeLimit);

        // Save the updated activity.
        dataAccessInterface.save(request.getUsername(), activity);

        // Success — notify presenter.
        outputBoundary.success(new SetTimeLimitUserData(activity.getName(), timeLimit));
    }

    /** A limit is valid if it is null (meaning "remove the limit") or strictly positive. */
    private static boolean isValidLimit(Duration timeLimit) {
        return timeLimit == null || !(timeLimit.isNegative() || timeLimit.isZero());
    }
}
