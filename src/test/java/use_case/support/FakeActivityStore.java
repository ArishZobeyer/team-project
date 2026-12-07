package use_case.support;

import entity.Activity;
import use_case.categorize_activity.CategorizeActivityDataAccessInterface;
import use_case.check_time_limit.CheckTimeLimitDataAccessInterface;
import use_case.create_activity.CreateActivityDataAccessInterface;
import use_case.delete_activity.DeleteActivityDataAccessInterface;
import use_case.delete_entry.DeleteEntryDataAccessInterface;
import use_case.edit_entry.EditEntryDataAccessInterface;
import use_case.set_time_limit.SetTimeLimitDataAccessInterface;
import use_case.start_activity.StartActivityDataAccessInterface;
import use_case.stop_activity.StopActivityDataAccessInterface;
import use_case.view_summary.ViewSummaryDataAccessInterface;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory stand-in for the activity data access layer, used by the use case tests.
 *
 * One class implements every activity-related data access interface, because they all
 * describe the same operations (retrieve, save, delete, ...). Each user has their own
 * activities, like the real storage. It also counts saves and deletes so tests can check
 * that an interactor did (or did not) write anything.
 */
public class FakeActivityStore implements
        CategorizeActivityDataAccessInterface,
        CheckTimeLimitDataAccessInterface,
        CreateActivityDataAccessInterface,
        DeleteActivityDataAccessInterface,
        DeleteEntryDataAccessInterface,
        EditEntryDataAccessInterface,
        SetTimeLimitDataAccessInterface,
        StartActivityDataAccessInterface,
        StopActivityDataAccessInterface,
        ViewSummaryDataAccessInterface {

    private final Map<String, Map<String, Activity>> activitiesByUser = new HashMap<>();
    private int saveCount;
    private int deleteCount;
    private String lastDeletedUsername;
    private String lastDeletedActivityId;

    /** Puts an activity in the store without counting it as a save() call. */
    public void add(String username, Activity activity) {
        forUser(username).put(activity.getId(), activity);
    }

    /** How many times save() was called. */
    public int getSaveCount() {
        return saveCount;
    }

    /** How many times delete() was called. */
    public int getDeleteCount() {
        return deleteCount;
    }

    /** The username passed to the most recent delete() call, or null if there was none. */
    public String getLastDeletedUsername() {
        return lastDeletedUsername;
    }

    /** The activity id passed to the most recent delete() call, or null if there was none. */
    public String getLastDeletedActivityId() {
        return lastDeletedActivityId;
    }

    private Map<String, Activity> forUser(String username) {
        return activitiesByUser.computeIfAbsent(username, u -> new LinkedHashMap<>());
    }

    @Override
    public Optional<Activity> retrieve(String username, String activityId) {
        return Optional.ofNullable(forUser(username).get(activityId));
    }

    @Override
    public Optional<Activity> getActivity(String username, String activityId) {
        return retrieve(username, activityId);
    }

    @Override
    public List<Activity> getActivities(String username) {
        return new ArrayList<>(forUser(username).values());
    }

    @Override
    public List<Activity> retrieveAll(String username) {
        return getActivities(username);
    }

    @Override
    public boolean existsByName(String username, String activityName) {
        for (Activity activity : forUser(username).values()) {
            if (activity.getName().equalsIgnoreCase(activityName)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void save(String username, Activity activity) {
        forUser(username).put(activity.getId(), activity);
        saveCount++;
    }

    @Override
    public void delete(String username, String activityId) {
        forUser(username).remove(activityId);
        deleteCount++;
        lastDeletedUsername = username;
        lastDeletedActivityId = activityId;
    }
}
