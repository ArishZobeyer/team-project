package use_case.support;

import use_case.categorize_activity.CategorizeActivityOutputBoundary;
import use_case.categorize_activity.CategorizeActivityUserData;
import use_case.check_time_limit.CheckTimeLimitOutputBoundary;
import use_case.check_time_limit.CheckTimeLimitUserData;
import use_case.create_activity.CreateActivityOutputBoundary;
import use_case.create_activity.CreateActivityUserData;
import use_case.delete_account.DeleteAccountOutputBoundary;
import use_case.delete_account.DeleteAccountUserData;
import use_case.delete_activity.DeleteActivityOutputBoundary;
import use_case.delete_activity.DeleteActivityUserData;
import use_case.delete_entry.DeleteEntryOutputBoundary;
import use_case.delete_entry.DeleteEntryUserData;
import use_case.edit_entry.EditEntryOutputBoundary;
import use_case.edit_entry.EditEntryUserData;
import use_case.set_time_limit.SetTimeLimitOutputBoundary;
import use_case.set_time_limit.SetTimeLimitUserData;
import use_case.start_activity.StartActivityOutputBoundary;
import use_case.start_activity.StartActivityUserData;
import use_case.stop_activity.StopActivityOutputBoundary;
import use_case.stop_activity.StopActivityUserData;
import use_case.view_summary.ViewSummaryOutputBoundary;
import use_case.view_summary.ViewSummaryUserData;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A presenter for tests: instead of updating a view, it remembers what the interactor
 * reported. It implements every success/failure output boundary, so the same class works
 * for all of those use cases.
 */
public class RecordingPresenter implements
        CategorizeActivityOutputBoundary,
        CheckTimeLimitOutputBoundary,
        CreateActivityOutputBoundary,
        DeleteAccountOutputBoundary,
        DeleteActivityOutputBoundary,
        DeleteEntryOutputBoundary,
        EditEntryOutputBoundary,
        SetTimeLimitOutputBoundary,
        StartActivityOutputBoundary,
        StopActivityOutputBoundary,
        ViewSummaryOutputBoundary {

    private final List<Object> successes = new ArrayList<>();
    private final List<String> failures = new ArrayList<>();

    @Override
    public void success(CategorizeActivityUserData userData) {
        successes.add(userData);
    }

    @Override
    public void success(CheckTimeLimitUserData userData) {
        successes.add(userData);
    }

    @Override
    public void success(CreateActivityUserData userData) {
        successes.add(userData);
    }

    @Override
    public void success(DeleteAccountUserData userData) {
        successes.add(userData);
    }

    @Override
    public void success(DeleteActivityUserData userData) {
        successes.add(userData);
    }

    @Override
    public void success(DeleteEntryUserData userData) {
        successes.add(userData);
    }

    @Override
    public void success(EditEntryUserData userData) {
        successes.add(userData);
    }

    @Override
    public void success(SetTimeLimitUserData userData) {
        successes.add(userData);
    }

    @Override
    public void success(StartActivityUserData userData) {
        successes.add(userData);
    }

    @Override
    public void success(StopActivityUserData userData) {
        successes.add(userData);
    }

    @Override
    public void success(ViewSummaryUserData userData) {
        successes.add(userData);
    }

    @Override
    public void failure(String message) {
        failures.add(message);
    }

    /** Asserts the interactor reported exactly one success and no failure, and returns the data. */
    public <T> T onlySuccess(Class<T> type) {
        assertTrue(failures.isEmpty(), "Unexpected failure: " + failures);
        assertEquals(1, successes.size(), "Expected exactly one success");
        return type.cast(successes.get(0));
    }

    /** Asserts the interactor reported exactly one failure and no success, and returns the message. */
    public String onlyFailure() {
        assertTrue(successes.isEmpty(), "Unexpected success: " + successes);
        assertEquals(1, failures.size(), "Expected exactly one failure");
        return failures.get(0);
    }
}
