package use_case.check_time_limit;

import java.time.Duration;
import java.util.Objects;

/*
 * CheckTimeLimitUserData
 * -----------------------
 * Immutable data returned by the Check Time Limit interactor.  Indicates
 * whether the activity is over its time budget and by how much.
 */
public class CheckTimeLimitUserData {

    private final String activityName;
    private final boolean isOverBudget;
    private final Duration timeRemaining;

    /**
     * Creates output data for a time-limit check.
     *
     * @param activityName   the name of the activity
     * @param isOverBudget   true if the activity has exceeded its budget
     * @param timeRemaining  time left (negative if over budget)
     */
    public CheckTimeLimitUserData(String activityName, boolean isOverBudget, Duration timeRemaining) {
        this.activityName = Objects.requireNonNull(activityName, "activityName cannot be null");
        this.isOverBudget = isOverBudget;
        this.timeRemaining = timeRemaining;
    }

    /** Returns the name of the activity that was checked. */
    public String getActivityName() {
        return activityName;
    }

    /** Returns true if the activity has used up its budget. */
    public boolean isOverBudget() {
        return isOverBudget;
    }

    /** Returns the time left (negative if over; null if no budget is set). */
    public Duration getTimeRemaining() {
        return timeRemaining;
    }
}
