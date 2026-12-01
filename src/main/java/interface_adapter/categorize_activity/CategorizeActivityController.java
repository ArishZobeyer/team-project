package interface_adapter.categorize_activity;

import use_case.categorize_activity.CategorizeActivityInputBoundary;
import use_case.categorize_activity.CategorizeActivityRequestData;

/**
 * Triggers the categorize_activity use case from the dashboard view.
 */
public class CategorizeActivityController {

    private final CategorizeActivityInputBoundary interactor;

    public CategorizeActivityController(CategorizeActivityInputBoundary interactor) {
        this.interactor = interactor;
    }

    /** Categorizes any uncategorized activities belonging to the given user. */
    public void execute(String username) {
        interactor.execute(new CategorizeActivityRequestData(username));
    }
}