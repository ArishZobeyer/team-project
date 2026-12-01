package use_case.categorize_activity;

import entity.Activity;
import java.util.Collections;
import java.util.List;

/**
 * Output data passed to the presenter containing the user's updated list of activities.
 */
public class CategorizeActivityUserData {

    private final List<Activity> activities;

    public CategorizeActivityUserData(List<Activity> activities) {
        this.activities = Collections.unmodifiableList(activities);
    }

    public List<Activity> getActivities() {
        return activities;
    }
}